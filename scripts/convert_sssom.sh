#!/usr/bin/env bash
# Converts SSSOM/TSV files with sssom-py to
#   <name>.sssom.ttl    SSSOM RDF (Turtle): the mapping set and every mapping with its metadata
#   <name>.sssom.owl    OWL (RDF/XML): each mapping as an annotated axiom, for OWL tools
#   <name>.sssom.json   SSSOM JSON
# and checks that every output parses. Used by the "Convert SSSOM" workflow and locally.
#
# sssom-py holds a whole mapping set in memory, so a mapping set with more than SSSOM_PART_SIZE
# mappings (default 100000; NCBI and UniProt) is converted in parts, split by split_sssom.sh:
# <name>_part01.sssom.ttl, <name>_part02.sssom.ttl, ... Every part has the full metadata
# header, including the same mapping_set_id, so together the parts form the one mapping set
# (the Turtle parts can simply be loaded into one graph).
#
# Usage: bash scripts/convert_sssom.sh <outputDir> <file.sssom.tsv> [<file.sssom.tsv> ...]
#   e.g. bash scripts/convert_sssom.sh converted datasources/*/recentData/*.sssom.tsv
#
# Needs uv (https://docs.astral.sh/uv/). The sssom-py version is pinned as in
# validate_sssom.sh; override with SSSOM_PY_VERSION.
set -euo pipefail

if [ "$#" -lt 2 ]; then
  echo "Usage: $0 <outputDir> <file.sssom.tsv> [<file.sssom.tsv> ...]" >&2
  exit 2
fi
if ! command -v uvx >/dev/null 2>&1; then
  echo "ERROR: uvx not found; install uv (https://docs.astral.sh/uv/) to convert SSSOM files." >&2
  exit 2
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
version="${SSSOM_PY_VERSION:-0.4.17}"
export PYTHONUTF8=1
sssom() { uvx --from "sssom==$version" sssom "$@"; }
python_sssom() { uvx --from "sssom==$version" python "$@"; }

output_dir="$1"; shift
mkdir -p "$output_dir"

# convert_one <file.sssom.tsv> <name>: writes <output_dir>/<name>.sssom.{ttl,owl,json}.
convert_one() {
  local file="$1" base="$output_dir/$2.sssom"
  echo "Converting $file"
  sssom convert "$file" --output-format ttl --output "$base.ttl"
  sssom convert "$file" --output-format owl --output "$base.owl.ttl"
  python_sssom "$script_dir/sssom_rdf_check.py" owl2xml "$base.owl.ttl" "$base.owl"
  rm -f "$base.owl.ttl"
  sssom convert "$file" --output-format json --output "$base.json"
  python_sssom "$script_dir/sssom_rdf_check.py" check "$base"
}

part_dir=$(mktemp -d)
trap 'rm -rf "$part_dir"' EXIT

for file in "$@"; do
  list=$(bash "$script_dir/split_sssom.sh" "$file" "$part_dir")
  mapfile -t parts <<< "$list"
  for part in "${parts[@]}"; do
    convert_one "$part" "$(basename "$part" .sssom.tsv)"
  done
  rm -f "${part_dir:?}"/*
done
