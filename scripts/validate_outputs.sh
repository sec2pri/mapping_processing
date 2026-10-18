#!/usr/bin/env bash
set -euo pipefail
source_name="$1"; output_dir="$2"; allow_empty_names="${3:-false}"
files=("${source_name}_priIDs.tsv" "${source_name}_secID2priID.tsv" "${source_name}_name2synonym.tsv" "${source_name}_secID2priID.sssom.tsv" "${source_name}_secID2priID.bridge")
for f in "${files[@]}"; do test -s "$output_dir/$f" || { echo "Missing/empty: $output_dir/$f"; exit 1; }; done
[ "$(head -n1 "$output_dir/${source_name}_priIDs.tsv" | tr -d '\r')" = 'primaryID' ]
[ "$(head -n1 "$output_dir/${source_name}_secID2priID.tsv" | tr -d '\r')" = $'primaryID\tsecondaryID' ]
[ "$(head -n1 "$output_dir/${source_name}_name2synonym.tsv" | tr -d '\r')" = $'primaryID\tname\tsynonym' ]
primary=$(tail -n+2 "$output_dir/${source_name}_priIDs.tsv" | wc -l | tr -d ' ')
pairs=$(tail -n+2 "$output_dir/${source_name}_secID2priID.tsv" | wc -l | tr -d ' ')
names=$(tail -n+2 "$output_dir/${source_name}_name2synonym.tsv" | wc -l | tr -d ' ')
[ "$primary" -gt 0 ] || { echo 'No primary IDs'; exit 1; }
[ "$pairs" -gt 0 ] || { echo 'No secondary mappings'; exit 1; }
if [ "$allow_empty_names" != true ]; then [ "$names" -gt 0 ] || { echo 'No name/synonym mappings'; exit 1; }; fi
echo "primary=$primary pairs=$pairs names=$names"
