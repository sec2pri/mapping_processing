#!/usr/bin/env bash
# Converts SSSOM/TSV files with sssom-py to
#   <name>.sssom.ttl    SSSOM RDF (Turtle): the mapping set and every mapping with its metadata
#   <name>.sssom.owl    OWL (RDF/XML): each mapping as an annotated axiom, for OWL tools
#   <name>.sssom.json   SSSOM JSON
# and checks that every output parses. Used by the "Convert SSSOM" workflow and locally.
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
for file in "$@"; do
  [ -s "$file" ] || { echo "ERROR: missing or empty: $file" >&2; exit 1; }
  name=$(basename "$file" .sssom.tsv)
  base="$output_dir/$name.sssom"
  echo "Converting $file"
  sssom convert "$file" --output-format ttl --output "$base.ttl"
  sssom convert "$file" --output-format owl --output "$base.owl.ttl"
  python_sssom "$script_dir/sssom_rdf_check.py" owl2xml "$base.owl.ttl" "$base.owl"
  rm -f "$base.owl.ttl"
  sssom convert "$file" --output-format json --output "$base.json"
  python_sssom "$script_dir/sssom_rdf_check.py" check "$base"
done
