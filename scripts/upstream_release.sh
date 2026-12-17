#!/usr/bin/env bash
# Prints the current upstream release of a source, without downloading its data files:
#   chebi    release number in the chebi.obo header (data-version), e.g. 258
#   hgnc     date of the newest quarterly archive that has both a complete set and a
#            withdrawn file, e.g. 2026-10-06 (HGNC file names carry this date)
#   uniprot  UniProtKB/Swiss-Prot release in reldate.txt, e.g. 2026_04
#
# Usage: bash scripts/upstream_release.sh <chebi|hgnc|uniprot>
# Exits 1 when the release cannot be read.
set -euo pipefail

if [ "$#" -ne 1 ]; then
  echo "Usage: $0 <chebi|hgnc|uniprot>" >&2
  exit 2
fi
source_name=${1,,}
repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)

fetch() {
  curl --fail --location --silent --show-error --retry 5 --retry-delay 2 --retry-all-errors "$@"
}

case "$source_name" in
  chebi)
    # shellcheck disable=SC1091
    . "$repo_root/datasources/chebi/config"
    # The header is in the first kilobyte, e.g. "data-version: 258" (or "chebi/258").
    release=$(fetch --range 0-1023 "$release_info_url" | tr -d '\r' |
      sed -nE 's#^data-version:[[:space:]]*(chebi/)?([0-9]+)[[:space:]]*$#\2#p' | head -n 1)
    ;;
  hgnc)
    listing=$(fetch --get "https://storage.googleapis.com/storage/v1/b/public-download-files/o" \
      --data-urlencode "prefix=hgnc/archive/archive/quarterly/tsv/" \
      --data-urlencode "maxResults=1000" \
      --data-urlencode "fields=items(name)")
    release=$(printf '%s\n' "$listing" |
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
      ')
    ;;
  uniprot)
    # shellcheck disable=SC1091
    . "$repo_root/datasources/uniprot/config"
    # e.g. "UniProtKB/Swiss-Prot Release 2026_04 of 04-Nov-2026"
    release=$(fetch "$reldate_url" | tr -d '\r' |
      sed -nE 's#^UniProtKB/Swiss-Prot Release ([0-9]{4}_[0-9]{2}) of .*$#\1#p' | head -n 1)
    ;;
  *)
    echo "Usage: $0 <chebi|hgnc|uniprot>" >&2
    exit 2
    ;;
esac

if [ -z "${release:-}" ]; then
  echo "ERROR: Could not read the current $source_name release from upstream." >&2
  exit 1
fi
printf '%s\n' "$release"
