#!/usr/bin/env bash
set -euo pipefail

usage() {
  echo "Usage: $0 [--force] <chebi|hgnc|ncbi|uniprot|wikidata|hmdb>" >&2
  echo "  --force  Download again even when the local copy is up to date." >&2
}

force=0
if [ "$#" -eq 2 ] && [ "$1" = "--force" ]; then
  force=1
  shift
fi

if [ "$#" -ne 1 ]; then
  usage
  exit 2
fi

source_name=${1,,}
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
repo_root=$(cd -- "$script_dir/.." && pwd)
cd "$repo_root"

# download <url> <destination> [check_newer]
# With check_newer=1 and an existing local copy, the file is downloaded only when the
# upstream copy is newer (unless --force was given). Sets downloaded=1 when a new file
# was saved and downloaded=0 when the local copy was already up to date.
download() {
  local url="$1"
  local destination="$2"
  local check_newer="${3:-0}"
  local temporary="${destination}.part"
  local http_status
  local curl_exit=0
  local time_condition=()

  downloaded=0
  if [ "$check_newer" -eq 1 ] && [ "$force" -eq 0 ] && [ -s "$destination" ]; then
    # Ask the server for the file only if it changed after the local copy's date.
    time_condition=(--time-cond "$destination")
    echo "Checking for a newer version of $url"
  else
    echo "Downloading $url"
  fi
  # Start clean so a resumed retry never appends to a stale file from an earlier run.
  rm -f "$temporary"
  # --retry-all-errors also retries dropped connections; --continue-at - resumes the partial file.
  # --remote-time gives the saved file the server's modification date, for the next check.
  http_status=$(curl --location --silent --show-error --remote-time \
    --retry 5 --retry-delay 2 --retry-all-errors --continue-at - \
    "${time_condition[@]}" \
    --output "$temporary" --write-out '%{http_code}' "$url") || curl_exit=$?
  if [ "$curl_exit" -ne 0 ]; then
    rm -f "$temporary"
    echo "WARNING: Could not download upstream file $url (curl exit code $curl_exit)." >&2
    return 1
  fi
  if [ "$http_status" = "304" ]; then
    rm -f "$temporary"
    echo "Up to date: $destination"
    return 0
  fi
  if [[ ! "$http_status" =~ ^2[0-9][0-9]$ ]]; then
    rm -f "$temporary"
    echo "WARNING: Upstream file is unavailable: $url (HTTP $http_status)." >&2
    return 1
  fi
  if [ ! -s "$temporary" ]; then
    rm -f "$temporary"
    echo "WARNING: Upstream file is empty: $url (HTTP $http_status)." >&2
    return 1
  fi
  mv "$temporary" "$destination"
  downloaded=1
  if [ "${#time_condition[@]}" -gt 0 ]; then
    echo "Downloaded newer version: $destination"
  fi
}

# extract_chebi <archive> <extracted file>
# Keeps the archive so its date can be compared upstream on the next run.
extract_chebi() {
  local archive="$1"
  local extracted="$2"
  if [ "$downloaded" -eq 1 ] || [ ! -s "$extracted" ]; then
    gunzip -kf "$archive" || {
      echo "WARNING: Could not extract ChEBI input $archive." >&2
      return 1
    }
  fi
}

# fetch_text <url>
# Prints a small upstream text file (release notes, checksums) without line-ending carriage returns.
fetch_text() {
  local text
  text=$(curl --fail --location --silent --show-error \
    --retry 5 --retry-delay 2 --retry-all-errors "$1") || return 1
  printf '%s\n' "${text//$'\r'/}"
}

# query_wikidata <endpoint> <query file> <destination>
# Runs a SPARQL query and saves the result as tab-separated values. QLever can answer with
# HTTP 200 and an error text (e.g. a timeout), so the result must start with a ?variable header.
query_wikidata() {
  local endpoint="$1"
  local query_file="$2"
  local destination="$3"
  local temporary="${destination}.part"
  local http_status
  local curl_exit=0

  echo "Querying $endpoint with $query_file"
  rm -f "$temporary"
  # POST, so long queries are not limited by URL length.
  http_status=$(curl --location --silent --show-error \
    --retry 5 --retry-delay 5 --retry-all-errors \
    --header "Accept: text/tab-separated-values" \
    --data-urlencode "query@$query_file" \
    --output "$temporary" --write-out '%{http_code}' "$endpoint") || curl_exit=$?
  if [ "$curl_exit" -ne 0 ]; then
    rm -f "$temporary"
    echo "WARNING: Wikidata query $query_file failed (curl exit code $curl_exit)." >&2
    return 1
  fi
  if [[ ! "$http_status" =~ ^2[0-9][0-9]$ ]] || ! grep -q '^?' < <(head -n 1 "$temporary") ||
    grep -qiE 'TimeoutException|<html' "$temporary"; then
    echo "WARNING: Wikidata query $query_file returned an error (HTTP $http_status):" >&2
    head -n 5 "$temporary" >&2
    rm -f "$temporary"
    return 1
  fi
  mv "$temporary" "$destination"
  echo "Saved $(($(wc -l < "$destination") - 1)) result rows to $destination"
}

downloaded=0
download_failed=0

case "$source_name" in
  chebi)
    # shellcheck disable=SC1091
    source datasources/chebi/config
    data_dir="$repo_root/datasources/chebi/data"
    mkdir -p "$data_dir"
    if download "$sec_ids_url" "$data_dir/$sec_ids_archive" 1; then
      extract_chebi "$data_dir/$sec_ids_archive" "$data_dir/$sec_ids_file" || download_failed=1
    else
      download_failed=1
    fi
    if download "$compounds_url" "$data_dir/$compounds_archive" 1; then
      extract_chebi "$data_dir/$compounds_archive" "$data_dir/$compounds_file" || download_failed=1
    else
      download_failed=1
    fi
    if download "$names_url" "$data_dir/$names_archive" 1; then
      extract_chebi "$data_dir/$names_archive" "$data_dir/$names_file" || download_failed=1
    else
      download_failed=1
    fi
    if [ "$download_failed" -eq 0 ]; then
      # The release number is not in the file names; read it from the ontology header,
      # e.g. "data-version: 258" (or "chebi/258") and "date: 04:12:2026 12:27".
      chebi_header=""
      if ! chebi_header=$(curl --fail --location --silent --show-error --range 0-1023 \
        --retry 5 --retry-delay 2 --retry-all-errors "$release_info_url"); then
        echo "WARNING: Could not read the ChEBI release information from $release_info_url." >&2
        download_failed=1
      fi
      chebi_header=${chebi_header//$'\r'/}
      chebi_release=$(printf '%s\n' "$chebi_header" | sed -nE 's#^data-version:[[:space:]]*(chebi/)?([0-9]+)[[:space:]]*$#\2#p' | head -n 1)
      chebi_header_date=$(printf '%s\n' "$chebi_header" | sed -nE 's#^date:[[:space:]]*([0-9]{2}):([0-9]{2}):([0-9]{4}).*$#\3-\2-\1#p' | head -n 1)
      if [ "$download_failed" -eq 0 ] && [ -z "$chebi_release" ]; then
        echo "WARNING: Could not find the ChEBI release number in $release_info_url." >&2
        download_failed=1
      fi
      if [ "$download_failed" -eq 0 ]; then
        if chebi_date=$(bash scripts/remote_modified_date.sh "$sec_ids_url" "$compounds_url" "$names_url"); then
          # Guard against reading the number of a different release than the files we have.
          if [ -n "$chebi_header_date" ] && [ "$chebi_header_date" != "$chebi_date" ]; then
            echo "WARNING: ChEBI release $chebi_release is dated $chebi_header_date, but the downloaded files are dated $chebi_date." >&2
            echo "WARNING: Upstream may be mid-release; try again later." >&2
            download_failed=1
          else
            printf '%s\n' "$chebi_release" > "$data_dir/release.txt"
            printf '%s\n' "$chebi_date" > "$data_dir/release_date.txt"
            echo "ChEBI release: $chebi_release ($chebi_date)"
            echo "ChEBI inputs are in $data_dir"
          fi
        else
          echo "WARNING: Could not retrieve ChEBI input modification dates from upstream." >&2
          download_failed=1
        fi
      fi
    fi
    ;;
  hgnc)
    data_dir="$repo_root/datasources/hgnc/data"
    mkdir -p "$data_dir"
    if ! hgnc_listing=$(
      curl --fail --location --silent --get \
        "https://storage.googleapis.com/storage/v1/b/public-download-files/o" \
        --data-urlencode "prefix=hgnc/archive/archive/quarterly/tsv/" \
        --data-urlencode "maxResults=1000" \
        --data-urlencode "fields=items(name)"
    ); then
      echo "WARNING: Could not retrieve the HGNC archive file listing from the upstream server." >&2
      exit 1
    fi
    if ! hgnc_dates=$(
      printf '%s\n' "$hgnc_listing" |
        grep -oE '"name"[[:space:]]*:[[:space:]]*"[^"]+"' |
        sed -E 's/^.*: "([^"]+)"$/\1/' |
        sed -nE 's#^.*/(hgnc_complete_set|withdrawn)_([0-9]{4}-[0-9]{2}-[0-9]{2})\.txt$#\1 \2#p' |
        awk '
          $1 == "hgnc_complete_set" { complete[$2] = 1 }
          $1 == "withdrawn" { withdrawn[$2] = 1 }
          END {
            for (date in complete) {
              if (date in withdrawn && date > latest) latest = date
            }
            if (latest != "") print latest
          }
        '
    ); then
      echo "WARNING: Could not parse the HGNC archive file listing." >&2
      exit 1
    fi
    if [ -z "$hgnc_dates" ]; then
      echo "WARNING: Could not identify the latest HGNC input files upstream." >&2
      exit 1
    fi
    hgnc_names=("hgnc_complete_set_${hgnc_dates}.txt" "withdrawn_${hgnc_dates}.txt")
    hgnc_base="https://storage.googleapis.com/public-download-files/hgnc/archive/archive/quarterly/tsv"
    # HGNC file names carry the release date, so an existing local file is that release.
    for hgnc_name in "${hgnc_names[@]}"; do
      if [ "$force" -eq 0 ] && [ -s "$data_dir/$hgnc_name" ]; then
        echo "Up to date: $data_dir/$hgnc_name"
      elif ! download "$hgnc_base/$hgnc_name" "$data_dir/$hgnc_name"; then
        download_failed=1
      fi
    done
    if [ "$download_failed" -eq 0 ]; then
      echo "HGNC complete file: $data_dir/${hgnc_names[0]}"
      echo "HGNC withdrawn file: $data_dir/${hgnc_names[1]}"
    fi
    ;;
  ncbi)
    # shellcheck disable=SC1091
    source datasources/ncbi/config
    data_dir="$repo_root/datasources/ncbi/data"
    mkdir -p "$data_dir"
    if ! download "$gene_history_url" "$data_dir/$gene_history_file"; then download_failed=1; fi
    if ! download "$gene_info_url" "$data_dir/$gene_info_file"; then download_failed=1; fi
    if [ "$download_failed" -eq 0 ]; then
      if ncbi_date=$(bash scripts/remote_modified_date.sh "$gene_history_url" "$gene_info_url"); then
        printf '%s\n' "$ncbi_date" > "$data_dir/release_date.txt"
        echo "NCBI release date: $ncbi_date"
        echo "NCBI inputs are in $data_dir"
      else
        echo "WARNING: Could not retrieve NCBI input modification dates from upstream." >&2
        download_failed=1
      fi
    fi
    ;;
  uniprot)
    # shellcheck disable=SC1091
    source datasources/uniprot/config
    data_dir="$repo_root/datasources/uniprot/data"
    mkdir -p "$data_dir"
    if ! download "$fasta_url" "$data_dir/$fasta_file" 1; then download_failed=1; fi
    if ! download "$deleted_url" "$data_dir/$deleted_file" 1; then download_failed=1; fi
    if ! download "$secondary_url" "$data_dir/$secondary_file" 1; then download_failed=1; fi
    if ! download "$dat_url" "$data_dir/$dat_file" 1; then download_failed=1; fi
    if [ "$download_failed" -eq 0 ]; then
      # Official release number and date, e.g.
      # "UniProtKB/Swiss-Prot Release 2026_04 of 04-Nov-2026".
      uniprot_reldate=""
      uniprot_release=""
      uniprot_date=""
      if ! uniprot_reldate=$(fetch_text "$reldate_url"); then
        echo "WARNING: Could not read the UniProt release information from $reldate_url." >&2
        download_failed=1
      else
        uniprot_line=$(printf '%s\n' "$uniprot_reldate" | grep -E '^UniProtKB/Swiss-Prot Release' | head -n 1 || true)
        uniprot_release=$(printf '%s\n' "$uniprot_line" | sed -nE 's#^.*Release ([0-9]{4}_[0-9]{2}) of .*$#\1#p')
        uniprot_day=$(printf '%s\n' "$uniprot_line" | sed -nE 's#^.* of ([0-9]{1,2}-[A-Za-z]{3}-[0-9]{4})[[:space:]]*$#\1#p')
        if [ -z "$uniprot_release" ] || [ -z "$uniprot_day" ] ||
          ! uniprot_date=$(date -u -d "${uniprot_day//-/ }" +%F 2>/dev/null); then
          echo "WARNING: Could not find the Swiss-Prot release number and date in $reldate_url." >&2
          download_failed=1
        fi
      fi

      # Check the FASTA and DAT files against the MD5 checksums published for this release.
      if [ "$download_failed" -eq 0 ]; then
        uniprot_metalink=""
        if ! uniprot_metalink=$(fetch_text "$metalink_url"); then
          echo "WARNING: Could not read the UniProt checksums from $metalink_url." >&2
          download_failed=1
        else
          metalink_release=$(printf '%s\n' "$uniprot_metalink" | sed -nE 's#^.*<version>([^<]+)</version>.*$#\1#p' | head -n 1)
          if [ "$metalink_release" != "$uniprot_release" ]; then
            echo "WARNING: UniProt release in reldate.txt ($uniprot_release) differs from RELEASE.metalink (${metalink_release:-none})." >&2
            echo "WARNING: Upstream may be mid-release; try again later." >&2
            download_failed=1
          else
            for checked_file in "$fasta_file" "$dat_file"; do
              expected_md5=$(printf '%s\n' "$uniprot_metalink" | awk -v name="$checked_file" '
                index($0, "<file name=\"" name "\"") { in_file = 1 }
                in_file && /<hash type="md5">/ {
                  sub(/^.*<hash type="md5">/, ""); sub(/<\/hash>.*$/, ""); print; exit
                }
                in_file && /<\/file>/ { in_file = 0 }
              ')
              if [ -z "$expected_md5" ]; then
                echo "WARNING: No MD5 checksum for $checked_file in $metalink_url." >&2
                download_failed=1
                continue
              fi
              actual_md5=$(md5sum "$data_dir/$checked_file" | cut -d ' ' -f 1)
              if [ "$actual_md5" != "$expected_md5" ]; then
                echo "WARNING: MD5 checksum of $data_dir/$checked_file does not match release $uniprot_release." >&2
                echo "WARNING: Expected $expected_md5, got $actual_md5. Download again with: bash scripts/download_source_files.sh --force uniprot" >&2
                download_failed=1
              else
                echo "MD5 checksum OK: $checked_file matches release $uniprot_release"
              fi
            done
          fi
        fi
      fi

      if [ "$download_failed" -eq 0 ]; then
        printf '%s\n' "$uniprot_release" > "$data_dir/release.txt"
        printf '%s\n' "$uniprot_date" > "$data_dir/release_date.txt"
        echo "UniProt release: $uniprot_release ($uniprot_date)"
        echo "UniProt inputs are in $data_dir"
      fi
    fi
    ;;
  wikidata)
    # shellcheck disable=SC1091
    source datasources/wikidata/config
    data_dir="$repo_root/datasources/wikidata/data"
    mkdir -p "$data_dir"
    # Wikidata changes continuously (the QLever index is updated live), so the queries always
    # run again; there is no "up to date" check and --force makes no difference here.
    wikidata_date=$(date -u +%F)
    for subset_query in $subsets; do
      subset=${subset_query%%:*}
      query_file="datasources/wikidata/queries/${subset_query#*:}"
      if ! query_wikidata "$endpoint" "$query_file" "$data_dir/$subset.tsv"; then
        download_failed=1
      fi
    done
    if [ "$download_failed" -eq 0 ]; then
      printf '%s\n' "$wikidata_date" > "$data_dir/release_date.txt"
      # Record which Wikidata dump the endpoint was built from, for traceability.
      if index_name=$(fetch_text "$endpoint?cmd=stats" | sed -nE 's/^[[:space:]]*"name-index":[[:space:]]*"(.*)",?[[:space:]]*$/\1/p' | head -n 1) &&
        [ -n "$index_name" ]; then
        printf '%s\n' "$index_name" > "$data_dir/index.txt"
        echo "QLever index: $index_name"
      else
        echo "WARNING: Could not read the QLever index description from $endpoint?cmd=stats." >&2
      fi
      echo "Wikidata query date: $wikidata_date"
      echo "Wikidata inputs are in $data_dir"
    fi
    ;;
  hmdb)
    echo "HMDB downloads require an active subscription; this script does not download HMDB data." >&2
    exit 1
    ;;
  *)
    usage
    exit 2
    ;;
esac

if [ "$download_failed" -ne 0 ]; then
  echo "WARNING: One or more $source_name files could not be downloaded; see the file-specific warnings above." >&2
  exit 1
fi
