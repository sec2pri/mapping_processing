#!/usr/bin/env bash
# Writes the update report of one datasource as Markdown, for the GitHub issue that the
# workflows create or update after a successful build:
#   - the release of the new mapping sets (mapping_set_version or mapping_date in the SSSOM header),
#   - per mapping set, the ID mappings added and removed since the baseline
#     (datasources/<source>/data/<name>_secID2priID.tsv, fetched by fetch_baseline.sh),
#   - the mapping statistics of scripts/mapping_stats.sh for this source.
#
# Usage: bash scripts/update_report.sh <source> <report.md>
#   e.g. bash scripts/update_report.sh chebi report.md
# Optional environment: BASELINE (what the baseline is, from fetch_baseline.sh).
# Prints the total number of added plus removed mappings, or "unknown" without a baseline,
# and writes it as changed=<number|unknown> to GITHUB_OUTPUT when that is set.
set -euo pipefail

if [ "$#" -ne 2 ]; then
  echo "Usage: $0 <source> <report.md>" >&2
  exit 2
fi
source_dir=${1,,}
report="$2"
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
repo_root=$(cd -- "$script_dir/.." && pwd)
data_dir="$repo_root/datasources/$source_dir/data"
out_dir="$repo_root/datasources/$source_dir/recentData"

shopt -s nullglob
new_files=("$out_dir"/*_secID2priID.tsv)
if [ "${#new_files[@]}" -eq 0 ]; then
  echo "ERROR: No mapping files in $out_dir" >&2
  exit 1
fi

# Release of the new mapping sets, from the first SSSOM header.
release=""
sssom_files=("$out_dir"/*.sssom.tsv)
if [ "${#sssom_files[@]}" -gt 0 ]; then
  header_value() { sed -nE "s/^# $1: '?([^']*)'?\r?\$/\\1/p" "${sssom_files[0]}" | head -n 1; }
  version=$(header_value mapping_set_version)
  date=$(header_value mapping_date)
  if [ -n "$version" ] && [ "$version" != "$date" ] && [ -n "$date" ]; then
    release="$version ($date)"
  else
    release="${version:-$date}"
  fi
fi

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

total_changed=0
have_baseline=0
rows=""
for new in "${new_files[@]}"; do
  file=$(basename "$new")
  name=${file%_secID2priID.tsv}
  old="$data_dir/$file"
  if [ -s "$old" ]; then
    # compare_mapping.sh writes its work files in the current directory.
    line=$(cd "$work" && bash "$script_dir/compare_mapping.sh" "$old" "$new" | tail -n 1)
    read -r old_count added removed rate < <(printf '%s\n' "$line" |
      sed -nE 's/^old=([0-9]+) added=([0-9]+) removed=([0-9]+) change=([0-9.]+)%$/\1 \2 \3 \4/p')
    if [ -z "${rate:-}" ]; then
      echo "ERROR: Unexpected compare_mapping.sh output for $name: $line" >&2
      exit 1
    fi
    have_baseline=1
    total_changed=$((total_changed + added + removed))
    rows+="| $name | $old_count | $added | $removed | ${rate}% |"$'\n'
  else
    rows+="| $name | – | – | – | no baseline |"$'\n'
  fi
done

{
  echo "**Release:** ${release:-unknown}  "
  echo "**Compared with:** ${BASELINE:-no baseline available}"
  echo
  echo "#### Changes in the ID mappings since the baseline"
  echo
  echo "| Mapping set | Mappings in baseline | Added | Removed | Change |"
  echo "| :--- | ---: | ---: | ---: | ---: |"
  printf '%s' "$rows"
  echo
  echo "#### Mapping statistics"
  echo
  echo "Primary: distinct primary IDs (names) with at least one secondary ID (synonym); secondary: distinct secondary IDs, withdrawn included (synonyms); mappings: all rows."
  echo
  echo '```'
  # Only the plain table, not the LaTeX cells after it.
  bash "$script_dir/mapping_stats.sh" "$source_dir" | sed '/^$/,$d'
  echo '```'
} > "$report"

changed=unknown
if [ "$have_baseline" -eq 1 ]; then changed=$total_changed; fi
if [ -n "${GITHUB_OUTPUT:-}" ]; then echo "changed=$changed" >> "$GITHUB_OUTPUT"; fi
echo "$changed"
