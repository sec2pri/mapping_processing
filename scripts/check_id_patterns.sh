#!/usr/bin/env bash
# Checks the IDs in <SOURCE>_secID2priID.tsv files against the source's ID pattern in the
# BridgeDb data source registry (datasources.tsv, column 10): every primary ID (or WITHDRAWN)
# and every secondary ID must match. Used by the NCBI, UniProt and Wikidata workflows.
#
# Usage: bash scripts/check_id_patterns.sh "<BridgeDb data source name>" <secID2priID.tsv> [...]
#   e.g. bash scripts/check_id_patterns.sh "Entrez Gene" datasources/ncbi/recentData/NCBI_secID2priID.tsv
# Set BRIDGEDB_DATASOURCES to another URL or a local copy of datasources.tsv.
#
# The patterns are Java regular expressions (\d and the like), so they are applied with grep -P.
# Their ^ and $ are moved around the whole pattern: some patterns are alternations (A|B|C) whose
# anchors would otherwise only apply to the first and last alternative.
set -euo pipefail

if [ "$#" -lt 2 ]; then
  echo "Usage: $0 \"<BridgeDb data source name>\" <secID2priID.tsv> [<secID2priID.tsv> ...]" >&2
  exit 2
fi
name="$1"; shift
registry="${BRIDGEDB_DATASOURCES:-https://raw.githubusercontent.com/bridgedb/datasources/main/datasources.tsv}"

if [ -f "$registry" ]; then
  table=$(cat "$registry")
elif ! table=$(curl --fail --silent --show-error --location --retry 3 "$registry"); then
  echo "ERROR: could not download the BridgeDb data source registry: $registry" >&2
  exit 1
fi
regex=$(printf '%s\n' "$table" | awk -F '\t' -v name="$name" '$1 == name { print $10; exit }')
if [ -z "$regex" ]; then
  echo "ERROR: no ID pattern for \"$name\" in $registry" >&2
  exit 1
fi

core=$(printf '%s' "$regex" | sed 's/^\^//; s/\$$//')
primary_pattern="^(?:${core}|WITHDRAWN)\$"
secondary_pattern="^(?:${core})\$"
echo "BridgeDb pattern for $name: $regex"

failed=0
for file in "$@"; do
  if [ ! -s "$file" ]; then
    echo "ERROR: missing or empty: $file" >&2
    failed=1
    continue
  fi
  for column in 1 2; do
    if [ "$column" -eq 1 ]; then kind=primary; pattern="$primary_pattern"; else kind=secondary; pattern="$secondary_pattern"; fi
    # Without the header line; grep -v exits 1 when every ID matches.
    invalid=$(tail -n +2 "$file" | cut -f "$column" | tr -d '\r' | grep -v -P "$pattern" || true)
    if [ -n "$invalid" ]; then
      echo "ERROR: $(printf '%s\n' "$invalid" | wc -l | tr -d ' ') $kind IDs in $file do not match $pattern; the first ones:" >&2
      printf '%s\n' "$invalid" | head -n 10 >&2
      failed=1
    else
      echo "OK  $file: all $kind IDs match"
    fi
  done
done
exit "$failed"
