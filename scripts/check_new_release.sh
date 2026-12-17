#!/usr/bin/env bash
# Decides whether a workflow run should build: compares the current upstream release
# (scripts/upstream_release.sh) with the release of the last successful build, which the
# workflow keeps as the artifact <source>_release (a file release.txt).
#
# Only a scheduled run stops early, when the release was already built. A run started by
# hand, by a push or by a pull request always builds.
#
# Usage: bash scripts/check_new_release.sh <chebi|hgnc|uniprot> <workflow file>
# Writes release=<current release> and build=<true|false> to GITHUB_OUTPUT (or stdout).
# Needs gh with GH_TOKEN (actions: read) to read the previous artifact; without it, it builds.
set -euo pipefail

if [ "$#" -ne 2 ]; then
  echo "Usage: $0 <chebi|hgnc|uniprot> <workflow file>" >&2
  exit 2
fi
source_name=${1,,}
workflow="$2"
artifact="${source_name}_release"
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)

current=$(bash "$script_dir/upstream_release.sh" "$source_name")

previous=""
run_id=""
if read -r run_id _ < <(bash "$script_dir/latest_artifact_run.sh" "$workflow" "$artifact"); then
  previous_dir=$(mktemp -d)
  if gh run download "$run_id" --repo "${GITHUB_REPOSITORY:?GITHUB_REPOSITORY is not set}" \
      --name "$artifact" --dir "$previous_dir" && [ -s "$previous_dir/release.txt" ]; then
    previous=$(tr -d '[:space:]' < "$previous_dir/release.txt")
  fi
  rm -rf "$previous_dir"
fi
message="Current $source_name release: $current; last built: ${previous:-unknown}"
echo "$message"

build=true
if [ "${GITHUB_EVENT_NAME:-}" = schedule ] && [ "$current" = "$previous" ]; then
  build=false
  message="$source_name release $current was already built (run $run_id); nothing to do."
  echo "::notice::$message"
fi
if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then
  echo "$message" >> "$GITHUB_STEP_SUMMARY"
fi

{
  echo "release=$current"
  echo "build=$build"
} >> "${GITHUB_OUTPUT:-/dev/stdout}"
