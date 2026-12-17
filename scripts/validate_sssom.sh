#!/usr/bin/env bash
# Validates SSSOM/TSV files against the SSSOM schema with sssom-py ("sssom validate"),
# in the GitHub workflows and locally. Fails if any file is invalid.
#
# Usage: bash scripts/validate_sssom.sh <file.sssom.tsv> [<file.sssom.tsv> ...]
#   e.g. bash scripts/validate_sssom.sh datasources/*/recentData/*.sssom.tsv
#
# Needs uv (https://docs.astral.sh/uv/): uvx runs sssom-py without installing it.
# The sssom-py version is pinned for reproducible results; override with SSSOM_PY_VERSION.
# sssom-py holds a whole mapping set in memory, so a file with more than SSSOM_PART_SIZE
# mappings (default 100000) is validated in parts, split by split_sssom.sh as for conversion.
set -euo pipefail

if [ "$#" -eq 0 ]; then
  echo "Usage: $0 <file.sssom.tsv> [<file.sssom.tsv> ...]" >&2
  exit 2
fi
if ! command -v uvx >/dev/null 2>&1; then
  echo "ERROR: uvx not found; install uv (https://docs.astral.sh/uv/) to validate SSSOM files." >&2
  exit 2
fi

script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
version="${SSSOM_PY_VERSION:-0.4.17}"
export PYTHONUTF8=1  # the files are UTF-8; without this, Windows reads them as cp1252
part_dir=$(mktemp -d)
trap 'rm -rf "$part_dir"' EXIT

# validate_one <file.sssom.tsv> <label>: prints VALID or INVALID with the errors; fails if invalid.
validate_one() {
  local log
  if log=$(uvx --from "sssom==$version" sssom validate "$1" 2>&1); then
    echo "VALID    $2"
  else
    echo "INVALID  $2"
    # The validation errors come before the Python traceback; show them (at most 50 lines)
    # and the last line, which counts them, instead of the traceback itself.
    printf '%s\n' "$log" | sed '/^Traceback (most recent call last):/,$d' | head -n 50 >&2
    printf '%s\n' "$log" | tail -n 1 >&2
    return 1
  fi
}

failed=0
for file in "$@"; do
  if [ ! -s "$file" ]; then
    echo "INVALID  $file (missing or empty)"
    failed=1
    continue
  fi
  if ! list=$(bash "$script_dir/split_sssom.sh" "$file" "$part_dir"); then
    echo "INVALID  $file (could not be split into parts)"
    failed=1
    continue
  fi
  mapfile -t parts <<< "$list"
  for part in "${parts[@]}"; do
    label="$file"
    [ "$part" = "$file" ] || label="$file, part $(basename "$part" .sssom.tsv | sed 's/.*_part//')"
    validate_one "$part" "$label" || failed=1
  done
  rm -f "${part_dir:?}"/*
done
exit "$failed"
