#!/usr/bin/env bash
# Descriptive statistics of the mapping files in datasources/*/recentData, for the manuscript
# table "Databases included in this project ... primary and secondary IDs and labels".
#
# IDs, from <name>_secID2priID.tsv:
#   primary IDs     distinct primary IDs with at least one secondary ID (WITHDRAWN not counted)
#   secondary IDs   distinct secondary IDs, withdrawn ones included
#   ID mappings     all rows: one per secondary-primary pair, plus one per withdrawn ID
# Labels, from <name>_name2synonym.tsv (HGNC and NCBI: <name>_symbol2alias.tsv):
#   primary labels    distinct names (symbols) with at least one synonym (alias)
#   secondary labels  distinct synonyms (aliases)
#   label mappings    all name-synonym rows
# Labels are counted as distinct strings: one label shared by several entries counts once.
#
# Usage: bash scripts/mapping_stats.sh [source]
#   source  only this datasource (e.g. chebi, wikidata); default: every datasource
# Prints a plain table, then the cells for the LaTeX table: "IDs; labels" per column
# (underscores in the names escaped as \_).
set -euo pipefail
repo_root=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)
source_dir="${1:-*}"
source_dir=${source_dir,,}

# Distinct values of columns 1 and 2, and the row count, of a TSV file without its header.
# Column 1 values equal to $3 are left out of the distinct count (used for WITHDRAWN).
count_columns() {
  local file="$1" first="$2" skip="${3:-}"
  tail -n +2 "$file" | tr -d '\r' | awk -F'\t' -v c1="$first" -v c2="$((first + 1))" -v skip="$skip" '
    { rows++; if ($c1 != skip && $c1 != "") a[$c1] = 1; if ($c2 != "") b[$c2] = 1 }
    END { na = 0; for (k in a) na++; nb = 0; for (k in b) nb++; print na, nb, rows + 0 }'
}

# 1234567 -> 1,234,567
thousands() { printf '%s' "$1" | sed -E ':a; s/^([0-9]+)([0-9]{3})/\1,\2/; ta'; }

rows=()
for file in "$repo_root"/datasources/$source_dir/recentData/*_secID2priID.tsv; do
  [ -e "$file" ] || continue
  name=$(basename "$file" _secID2priID.tsv)
  dir=$(dirname "$file")
  read -r primary_ids secondary_ids id_mappings < <(count_columns "$file" 1 WITHDRAWN)

  labels_file="$dir/${name}_name2synonym.tsv"
  [ -e "$labels_file" ] || labels_file="$dir/${name}_symbol2alias.tsv"
  if [ -s "$labels_file" ]; then
    # Columns: primaryID, name, synonym -> count names (2) and synonyms (3).
    read -r primary_labels secondary_labels label_mappings < <(count_columns "$labels_file" 2)
  else
    primary_labels=0 secondary_labels=0 label_mappings=0
  fi
  rows+=("$name $primary_ids $primary_labels $secondary_ids $secondary_labels $id_mappings $label_mappings")
done

printf '%-22s %12s %14s %14s %16s %12s %15s\n' Mapping 'Primary IDs' 'Primary labels' \
  'Secondary IDs' 'Secondary labels' 'ID mappings' 'Label mappings'
for row in "${rows[@]}"; do
  read -r name pi pl si sl im lm <<< "$row"
  printf '%-22s %12s %14s %14s %16s %12s %15s\n' "$name" "$pi" "$pl" "$si" "$sl" "$im" "$lm"
done

echo
echo 'LaTeX cells (Primary IDs; labels & Secondary IDs; labels & Mappings IDs; labels):'
for row in "${rows[@]}"; do
  read -r name pi pl si sl im lm <<< "$row"
  printf '%-22s & %s; %s & %s; %s & %s; %s \\\\\n' "${name//_/\\_}" \
    "$(thousands "$pi")" "$(thousands "$pl")" "$(thousands "$si")" "$(thousands "$sl")" \
    "$(thousands "$im")" "$(thousands "$lm")"
done
