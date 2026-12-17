#!/usr/bin/env bash
set -euo pipefail
source_name="$1"; output_dir="$2"; allow_empty_names="${3:-false}"
# HGNC names its label file <source>_symbol2alias.tsv; the other sources use name2synonym.
names_file="${source_name}_name2synonym.tsv"; names_header=$'primaryID\tname\tsynonym'
if [ ! -e "$output_dir/$names_file" ] && [ -e "$output_dir/${source_name}_symbol2alias.tsv" ]; then
  names_file="${source_name}_symbol2alias.tsv"; names_header=$'primaryID\tsymbol\talias'
fi
files=("${source_name}_priIDs.tsv" "${source_name}_secID2priID.tsv" "$names_file" "${source_name}_secID2priID.sssom.tsv" "${source_name}_secID2priID.bridge")
for f in "${files[@]}"; do test -s "$output_dir/$f" || { echo "Missing/empty: $output_dir/$f"; exit 1; }; done
[ "$(head -n1 "$output_dir/${source_name}_priIDs.tsv" | tr -d '\r')" = 'primaryID' ]
[ "$(head -n1 "$output_dir/${source_name}_secID2priID.tsv" | tr -d '\r')" = $'primaryID\tsecondaryID' ]
[ "$(head -n1 "$output_dir/$names_file" | tr -d '\r')" = "$names_header" ]
primary=$(tail -n+2 "$output_dir/${source_name}_priIDs.tsv" | wc -l | tr -d ' ')
pairs=$(tail -n+2 "$output_dir/${source_name}_secID2priID.tsv" | wc -l | tr -d ' ')
names=$(tail -n+2 "$output_dir/$names_file" | wc -l | tr -d ' ')
[ "$primary" -gt 0 ] || { echo 'No primary IDs'; exit 1; }
[ "$pairs" -gt 0 ] || { echo 'No secondary mappings'; exit 1; }
if [ "$allow_empty_names" != true ]; then [ "$names" -gt 0 ] || { echo 'No name/synonym mappings'; exit 1; }; fi
# Primary ID consistency: every primary ID a secondary ID maps to (WITHDRAWN aside) is in the
# primary ID list.
missing=$(comm -23 \
  <(tail -n+2 "$output_dir/${source_name}_secID2priID.tsv" | cut -f1 | tr -d '\r' | grep -vx 'WITHDRAWN' | LC_ALL=C sort -u) \
  <(tail -n+2 "$output_dir/${source_name}_priIDs.tsv" | cut -f1 | tr -d '\r' | LC_ALL=C sort -u))
if [ -n "$missing" ]; then
  echo "Mapped primary IDs missing from ${source_name}_priIDs.tsv ($(printf '%s\n' "$missing" | wc -l | tr -d ' ')), the first ones:"
  printf '%s\n' "$missing" | head -n 20
  exit 1
fi
echo "primary=$primary pairs=$pairs names=$names"
