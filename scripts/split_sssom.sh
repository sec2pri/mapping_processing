#!/usr/bin/env bash
# Splits an SSSOM/TSV file into parts for sssom-py, which holds a whole mapping set in memory
# (about 1.5 GB per 100,000 mappings for the Turtle conversion; a GitHub runner has 7-16 GB).
# Used by validate_sssom.sh and convert_sssom.sh, so every SSSOM file is checked against the
# same limit, whatever its source.
#
# A file with at most <partSize> mappings is not copied: its own path is printed. A larger file
# is written to <outDir>/<name>_part01.sssom.tsv, <name>_part02.sssom.tsv, ... and the part
# paths are printed, one per line. Every part has the full metadata header (the # lines,
# including the same mapping_set_id) and the column header, then the next <partSize> mappings,
# so together the parts form the one mapping set.
#
# Usage: bash scripts/split_sssom.sh <file.sssom.tsv> <outDir> [<partSize>]
#   partSize defaults to SSSOM_PART_SIZE, or 100000.
set -euo pipefail

if [ "$#" -lt 2 ]; then
  echo "Usage: $0 <file.sssom.tsv> <outDir> [<partSize>]" >&2
  exit 2
fi
file="$1"
out_dir="$2"
part_size="${3:-${SSSOM_PART_SIZE:-100000}}"
case "$part_size" in
  ''|*[!0-9]*|0) echo "ERROR: part size must be a positive number: $part_size" >&2; exit 2 ;;
esac
[ -s "$file" ] || { echo "ERROR: missing or empty: $file" >&2; exit 1; }

# Mapping rows: all lines after the metadata (#) lines and the column header.
rows=$(awk '/^#/ && !seen { next } { seen = 1; n++ } END { print (n > 0 ? n - 1 : 0) }' "$file")
if [ "$rows" -le "$part_size" ]; then
  printf '%s\n' "$file"
  exit 0
fi

name=$(basename "$file" .sssom.tsv)
mkdir -p "$out_dir"
rm -f "$out_dir/${name}"_part[0-9]*.sssom.tsv
echo "$file has $rows mappings: in parts of $part_size" >&2
awk -v size="$part_size" -v prefix="$out_dir/${name}_part" '
  /^#/ && !body { head = head $0 "\n"; next }
  !body { head = head $0 "\n"; body = 1; next }
  {
    if (n % size == 0) {
      if (out != "") close(out)
      out = sprintf("%s%02d.sssom.tsv", prefix, ++part)
      printf "%s", head > out
      print out
    }
    print > out
    n++
  }' "$file"
