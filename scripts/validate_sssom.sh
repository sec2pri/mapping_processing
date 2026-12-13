#!/usr/bin/env bash
# Validates SSSOM/TSV files against the SSSOM schema with sssom-py ("sssom validate"),
# in the GitHub workflows and locally. Fails if any file is invalid.
#
# Usage: bash scripts/validate_sssom.sh <file.sssom.tsv> [<file.sssom.tsv> ...]
#   e.g. bash scripts/validate_sssom.sh datasources/*/recentData/*.sssom.tsv
#
# Needs uv (https://docs.astral.sh/uv/): uvx runs sssom-py without installing it.
# The sssom-py version is pinned for reproducible results; override with SSSOM_PY_VERSION.
set -euo pipefail

if [ "$#" -eq 0 ]; then
  echo "Usage: $0 <file.sssom.tsv> [<file.sssom.tsv> ...]" >&2
  exit 2
fi
if ! command -v uvx >/dev/null 2>&1; then
  echo "ERROR: uvx not found; install uv (https://docs.astral.sh/uv/) to validate SSSOM files." >&2
  exit 2
fi

version="${SSSOM_PY_VERSION:-0.4.17}"
export PYTHONUTF8=1  # the files are UTF-8; without this, Windows reads them as cp1252
failed=0
for file in "$@"; do
  if [ ! -s "$file" ]; then
    echo "INVALID  $file (missing or empty)"
    failed=1
    continue
  fi
  if log=$(uvx --from "sssom==$version" sssom validate "$file" 2>&1); then
    echo "VALID    $file"
  else
    echo "INVALID  $file"
    printf '%s\n' "$log" | tail -n 20 >&2
    failed=1
  fi
done
exit "$failed"
