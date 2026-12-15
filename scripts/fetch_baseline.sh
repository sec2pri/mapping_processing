#!/usr/bin/env bash
# Fetches the previous version of a source's mapping file(s), to compare the new build with,
# into datasources/<source>/data/ (where the workflows' comparison steps look for them):
#   1. If datasources/<source>/config sets zenodo_record=<record ID>: from that Zenodo record
#      (a published release). Every file must be in the record, or the script fails.
#   2. Otherwise: from the artifact of the latest successful run of the same workflow,
#      preferably on the default branch (any branch while the default branch has none).
#   3. If neither is available: a warning, and the comparison is skipped as before.
#
# Usage: bash scripts/fetch_baseline.sh <source> <workflow file> <artifact name> <file> [<file> ...]
#   e.g. bash scripts/fetch_baseline.sh chebi chebi.yml chebi_processed_data ChEBI_secID2priID.tsv
# Needs gh with GH_TOKEN (actions: read) and GITHUB_REPOSITORY for the artifact, curl and jq
# for Zenodo. GITHUB_OUTPUT, when set, gets baseline=<description>.
set -euo pipefail

if [ "$#" -lt 4 ]; then
  echo "Usage: $0 <source> <workflow file> <artifact name> <file> [<file> ...]" >&2
  exit 2
fi
source_name="$1"; workflow="$2"; artifact="$3"; shift 3
data_dir="datasources/$source_name/data"
mkdir -p "$data_dir"

zenodo_record=""
# shellcheck disable=SC1090
[ -f "datasources/$source_name/config" ] && zenodo_record=$(. "datasources/$source_name/config"; echo "${zenodo_record:-}")

report() {
  echo "Baseline: $1"
  if [ -n "${GITHUB_OUTPUT:-}" ]; then echo "baseline=$1" >> "$GITHUB_OUTPUT"; fi
}

# 1. A published release on Zenodo.
if [ -n "$zenodo_record" ]; then
  record=$(curl --fail --silent --show-error --location --retry 3 "https://zenodo.org/api/records/$zenodo_record")
  for file in "$@"; do
    url=$(printf '%s' "$record" | jq -r --arg key "$file" '.files[]? | select(.key == $key) | .links.self' | head -n 1)
    if [ -z "$url" ]; then
      echo "ERROR: $file is not in Zenodo record $zenodo_record (zenodo_record in datasources/$source_name/config)." >&2
      exit 1
    fi
    curl --fail --silent --show-error --location --retry 3 --output "$data_dir/$file" "$url"
  done
  report "Zenodo record $zenodo_record"
  exit 0
fi

# 2. The artifact of the latest successful earlier run of this workflow.
if ! command -v gh >/dev/null 2>&1 || [ -z "${GITHUB_REPOSITORY:-}" ]; then
  echo "::warning::No baseline: no zenodo_record for $source_name, and no gh/GITHUB_REPOSITORY to find an earlier run; the comparison is skipped."
  report "none"
  exit 0
fi
repo="$GITHUB_REPOSITORY"
default_branch=$(gh api "repos/$repo" --jq '.default_branch')
latest_run() {  # [branch]
  local args=(--repo "$repo" --workflow "$workflow" --status success --limit 10 --json databaseId)
  if [ -n "${1:-}" ]; then args+=(--branch "$1"); fi
  gh run list "${args[@]}" --jq "[.[] | select(.databaseId != ${GITHUB_RUN_ID:-0})][0].databaseId // empty"
}
run_id=$(latest_run "$default_branch")
where="$default_branch"
if [ -z "$run_id" ]; then
  run_id=$(latest_run)
  where="any branch"
fi
if [ -z "$run_id" ]; then
  echo "::warning::No baseline: no zenodo_record for $source_name and no earlier successful run of $workflow; the comparison is skipped."
  report "none"
  exit 0
fi

download_dir=$(mktemp -d)
trap 'rm -rf "$download_dir"' EXIT
if ! gh run download "$run_id" --repo "$repo" --name "$artifact" --dir "$download_dir"; then
  echo "::warning::No baseline: the artifact $artifact of run $run_id could not be downloaded (expired?); the comparison is skipped."
  report "none"
  exit 0
fi
for file in "$@"; do
  if [ ! -s "$download_dir/$file" ]; then
    echo "::warning::$file is not in the artifact $artifact of run $run_id; it is not compared."
    continue
  fi
  cp "$download_dir/$file" "$data_dir/$file"
done
report "run $run_id of $workflow ($where)"
