#!/usr/bin/env bash
set -euo pipefail

usage() {
  echo "Usage: $0 <chebi|hmdb|hgnc|ncbi|uniprot|wikidata|all>" >&2
}

if [ "$#" -ne 1 ]; then
  usage
  exit 2
fi

source_name=${1,,}
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
repo_root=$(cd -- "$script_dir/.." && pwd)
jar="$repo_root/java/target/mapping-preprocessing-1.0.0-jar-with-dependencies.jar"

if ! command -v java >/dev/null 2>&1; then
  echo "Java runtime was not found on PATH in this shell." >&2
  if grep -qiE 'microsoft|wsl' /proc/version 2>/dev/null; then
    echo "This appears to be WSL. Either install Java inside WSL (run these in a WSL terminal, not PowerShell):" >&2
    echo "  sudo apt update && sudo apt install -y default-jre" >&2
    echo "Or run this script from Git Bash, which can use a Java installation on Windows." >&2
  else
    echo "Install a Java runtime or add its bin directory to PATH, then rerun this script." >&2
  fi
  exit 1
fi

if [ ! -s "$jar" ]; then
  echo "Executable JAR not found: $jar" >&2
  echo "Build it first: mvn clean package (from the repository root)" >&2
  exit 1
fi

check_inputs() {
  local source_name="$1"
  shift
  local missing=0
  local file
  for file in "$@"; do
    if [ ! -s "$file" ]; then
      echo "WARNING: $source_name input file is not available locally: $file" >&2
      missing=1
    fi
  done
  if [ "$missing" -ne 0 ]; then
    echo "WARNING: Skipping $source_name mapping; download its inputs with: bash scripts/download_source_files.sh $source_name" >&2
    return 1
  fi
}

run_chebi() {
  # shellcheck disable=SC1091
  license=""  # never inherit the previous source's license
  source "$repo_root/datasources/chebi/config"
  local data_dir="$repo_root/datasources/chebi/data"
  local output_dir="$repo_root/datasources/chebi/recentData"
  local release_number release_date
  check_inputs ChEBI "$data_dir/$sec_ids_file" "$data_dir/$compounds_file" "$data_dir/$names_file" \
    "$data_dir/release.txt" "$data_dir/release_date.txt" || return 1
  release_number=$(<"$data_dir/release.txt")
  release_date=$(<"$data_dir/release_date.txt")
  if [[ ! "$release_number" =~ ^[0-9]+$ ]]; then
    echo "WARNING: ChEBI release number is invalid in $data_dir/release.txt: $release_number" >&2
    return 1
  fi
  if [[ ! "$release_date" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]]; then
    echo "WARNING: ChEBI release date is invalid in $data_dir/release_date.txt: $release_date" >&2
    return 1
  fi
  echo "Generating ChEBI mappings for release $release_number ($release_date)..."
  java -Dsec2pri.license="$license" -cp "$jar" "$java_class" \
    "$data_dir/$sec_ids_file" "$data_dir/$compounds_file" "$data_dir/$names_file" "$output_dir" \
    "$release_number" "$release_date" "$provider" || return $?
}

run_hmdb() {
  # shellcheck disable=SC1091
  license=""  # never inherit the previous source's license
  source "$repo_root/datasources/hmdb/config"
  local data_dir="$repo_root/datasources/hmdb/data"
  local output_dir="$repo_root/datasources/hmdb/recentData"
  local input_path release_version release_date source_provider
  input_path="$data_dir/$input_file"
  if [ ! -s "$input_path" ]; then
    echo "WARNING: HMDB input file is not available locally: $input_path" >&2
    echo "WARNING: HMDB downloads require a subscription; provide the archive before running HMDB mappings." >&2
    return 1
  fi

  release_version=${release:-}
  if [[ -z "$release_version" || "$release_version" == SET_* ]]; then
    echo "WARNING: HMDB release is not configured; set release in datasources/hmdb/config." >&2
    return 1
  fi

  release_date=${date:-}
  if [[ -z "$release_date" || "$release_date" == SET_* ]]; then
    if ! release_date=$(date -u -r "$input_path" +%F); then
      echo "WARNING: Could not determine the download date from $input_path; set date in datasources/hmdb/config." >&2
      return 1
    fi
  fi

  source_provider=${provider:-}
  if [[ -z "$source_provider" || "$source_provider" == SET_* ]]; then
    echo "WARNING: HMDB provider is not configured; set provider in datasources/hmdb/config." >&2
    return 1
  fi

  echo "Generating HMDB mappings for release $release_version ($release_date)..."
  java -Dsec2pri.license="$license" -cp "$jar" "$java_class" \
    "$input_path" "$input_path" "$output_dir" \
    "$release_version" "$release_date" "$source_provider" "$system_code" || return $?
}

run_hgnc() {
  # shellcheck disable=SC1091
  license=""  # never inherit the previous source's license
  source "$repo_root/datasources/hgnc/config"
  local data_dir="$repo_root/datasources/hgnc/data"
  local output_dir="$repo_root/datasources/hgnc/recentData"
  local complete_files withdrawn_files complete_file withdrawn_file release_date
  shopt -s nullglob
  complete_files=("$data_dir"/hgnc_complete_set_????-??-??.txt)
  withdrawn_files=("$data_dir"/withdrawn_????-??-??.txt)
  shopt -u nullglob
  if [ "${#complete_files[@]}" -eq 0 ]; then
    echo "WARNING: HGNC complete-set input is not available in $data_dir." >&2
    echo "WARNING: Skipping HGNC mapping; download its inputs with: bash scripts/download_source_files.sh hgnc" >&2
    return 1
  fi
  if [ "${#withdrawn_files[@]}" -eq 0 ]; then
    echo "WARNING: HGNC withdrawn input is not available in $data_dir." >&2
    echo "WARNING: Skipping HGNC mapping; download its inputs with: bash scripts/download_source_files.sh hgnc" >&2
    return 1
  fi
  complete_file=${complete_files[${#complete_files[@]}-1]}
  withdrawn_file=${withdrawn_files[${#withdrawn_files[@]}-1]}
  release_date=${complete_file##*_}
  release_date=${release_date%.txt}
  if [[ "$withdrawn_file" != *"_${release_date}.txt" ]]; then
    echo "Latest HGNC complete and withdrawn files have different dates." >&2
    echo "Complete: $complete_file" >&2
    echo "Withdrawn: $withdrawn_file" >&2
    return 1
  fi
  echo "Generating HGNC mappings for $release_date..."
  java -Dsec2pri.license="$license" -cp "$jar" "$java_class" \
    "$withdrawn_file" "$complete_file" "$output_dir" \
    "$release_date" "$release_date" "$provider" "$system_code" || return $?
}

run_ncbi() {
  # shellcheck disable=SC1091
  license=""  # never inherit the previous source's license
  source "$repo_root/datasources/ncbi/config"
  local data_dir="$repo_root/datasources/ncbi/data"
  local output_dir="$repo_root/datasources/ncbi/recentData"
  local release_date
  check_inputs NCBI "$data_dir/$gene_history_file" "$data_dir/$gene_info_file" "$data_dir/release_date.txt" || return 1
  release_date=$(<"$data_dir/release_date.txt")
  if [[ ! "$release_date" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]]; then
    echo "WARNING: NCBI release date is invalid in $data_dir/release_date.txt: $release_date" >&2
    return 1
  fi
  echo "Generating NCBI mappings for $release_date..."
  java -Dsec2pri.license="$license" -cp "$jar" "$java_class" \
    "$data_dir/$gene_history_file" "$data_dir/$gene_info_file" "$output_dir" \
    "$release" "$release_date" "$provider" || return $?
}

run_uniprot() {
  # shellcheck disable=SC1091
  license=""  # never inherit the previous source's license
  source "$repo_root/datasources/uniprot/config"
  local data_dir="$repo_root/datasources/uniprot/data"
  local output_dir="$repo_root/datasources/uniprot/recentData"
  local release_number release_date
  check_inputs UniProt "$data_dir/$fasta_file" "$data_dir/$deleted_file" "$data_dir/$secondary_file" \
    "$data_dir/$dat_file" "$data_dir/release.txt" "$data_dir/release_date.txt" || return 1
  release_number=$(<"$data_dir/release.txt")
  release_date=$(<"$data_dir/release_date.txt")
  if [[ ! "$release_number" =~ ^[0-9]{4}_[0-9]{2}$ ]]; then
    echo "WARNING: UniProt release number is invalid in $data_dir/release.txt: $release_number" >&2
    return 1
  fi
  if [[ ! "$release_date" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]]; then
    echo "WARNING: UniProt release date is invalid in $data_dir/release_date.txt: $release_date" >&2
    return 1
  fi
  echo "Generating UniProt mappings for release $release_number ($release_date)..."
  java -Dsec2pri.license="$license" -cp "$jar" "$java_class" \
    "$data_dir/$fasta_file" "$data_dir/$deleted_file" "$data_dir/$secondary_file" "$data_dir/$dat_file" \
    "$output_dir" "$release_number" "$release_date" "$provider" "$system_code" || return $?
}

run_wikidata() {
  license=""  # never inherit the previous source's license
  # shellcheck disable=SC1091
  source "$repo_root/datasources/wikidata/config"
  local data_dir="$repo_root/datasources/wikidata/data"
  local output_dir="$repo_root/datasources/wikidata/recentData"
  local release_date subset_query subset input_files=()
  for subset_query in $subsets; do
    input_files+=("$data_dir/${subset_query%%:*}.tsv")
  done
  check_inputs Wikidata "${input_files[@]}" "$data_dir/release_date.txt" || return 1
  release_date=$(<"$data_dir/release_date.txt")
  if [[ ! "$release_date" =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}$ ]]; then
    echo "WARNING: Wikidata query date is invalid in $data_dir/release_date.txt: $release_date" >&2
    return 1
  fi
  # Wikidata has no release numbers: the query date is both version and date. The SSSOM
  # description also names the Wikidata dump that the QLever index was built from, when known.
  local release_note=""
  if [ -s "$data_dir/dump_date.txt" ]; then
    release_note="queried on QLever, built from the Wikidata dump of $(<"$data_dir/dump_date.txt")"
    if [ -s "$data_dir/index.txt" ] && grep -q 'updated LIVE' "$data_dir/index.txt"; then
      release_note+=" with live updates"
    fi
  fi
  for subset_query in $subsets; do
    subset=${subset_query%%:*}
    echo "Generating Wikidata $subset mappings for $release_date..."
    java -Dsec2pri.license="$license" -Dsec2pri.releaseNote="$release_note" -cp "$jar" "$java_class" \
      "$data_dir/$subset.tsv" "$subset" "$output_dir" \
      "$release_date" "$release_date" "$provider" "$system_code" || return $?
  done
}

# Runs one source with the same start/finish lines for every database. The converter
# prints one summary line per mapping set (counts of the rows written to recentData).
declare -a summary=()
run_source() {
  local name="$1" label="$2" started status=0 seconds
  echo "=== $label: started $(date '+%F %T') ==="
  started=$(date +%s)
  "run_$name" || status=$?
  seconds=$(( $(date +%s) - started ))
  if [ "$status" -eq 0 ]; then
    echo "=== $label: OK (${seconds}s) ==="
    summary+=("$(printf '%-9s OK      %5ss' "$label" "$seconds")")
  else
    echo "=== $label: FAILED (exit $status, ${seconds}s); see the messages above ===" >&2
    summary+=("$(printf '%-9s FAILED  %5ss' "$label" "$seconds")")
  fi
  echo
  return "$status"
}

label_of() {
  case "$1" in
    chebi) echo ChEBI ;; hmdb) echo HMDB ;; hgnc) echo HGNC ;;
    ncbi) echo NCBI ;; uniprot) echo UniProt ;; wikidata) echo Wikidata ;;
  esac
}

cd "$repo_root"
case "$source_name" in
  chebi|hmdb|hgnc|ncbi|uniprot|wikidata)
    run_source "$source_name" "$(label_of "$source_name")"
    ;;
  all)
    failed=0
    for source_name in chebi hmdb hgnc ncbi uniprot wikidata; do
      run_source "$source_name" "$(label_of "$source_name")" || failed=1
    done
    echo "Summary:"
    printf '  %s\n' "${summary[@]}"
    if [ "$failed" -ne 0 ]; then
      echo "WARNING: Some mappings were skipped or failed; see the source messages above." >&2
      exit 1
    fi
    ;;
  *)
    usage
    exit 2
    ;;
esac
