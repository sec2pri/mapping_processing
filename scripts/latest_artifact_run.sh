#!/usr/bin/env bash
# Prints "<run ID> <branch>" of the latest successful run of a workflow that still has a given
# artifact (not expired), preferring runs on the default branch; prints nothing if there is
# none. A successful run may have no artifact: the UniProt workflow, for example, stops early
# when there is no new release. The current run (GITHUB_RUN_ID) is never chosen.
#
# Usage: bash scripts/latest_artifact_run.sh <workflow file> <artifact name>
#   e.g. bash scripts/latest_artifact_run.sh uniprot.yml uniprot_processed
# Optional: PREFERRED_BRANCH=<branch> prefers runs on that branch, before the default branch
# (sssom2rdf.yml uses it to convert the builds of its own branch).
# Needs gh with GH_TOKEN (actions: read) and GITHUB_REPOSITORY.
set -euo pipefail

if [ "$#" -ne 2 ]; then
  echo "Usage: $0 <workflow file> <artifact name>" >&2
  exit 2
fi
workflow="$1"; artifact="$2"
repo="${GITHUB_REPOSITORY:?GITHUB_REPOSITORY is not set}"

default_branch=$(gh api "repos/$repo" --jq '.default_branch')
successful=$(gh run list --repo "$repo" --workflow "$workflow" --status success --limit 100 \
  --json databaseId --jq '.[].databaseId' | tr '\n' ' ')

# Artifacts are listed newest first.
gh api "repos/$repo/actions/artifacts?name=$artifact&per_page=100" \
  --jq '.artifacts[] | select(.expired | not) | "\(.workflow_run.id) \(.workflow_run.head_branch)"' |
  awk -v current="${GITHUB_RUN_ID:-0}" -v default_branch="$default_branch" \
      -v preferred="${PREFERRED_BRANCH:-}" -v successful="$successful" '
    BEGIN { n = split(successful, ids, " "); for (i = 1; i <= n; i++) ok[ids[i]] = 1 }
    $1 != current && ($1 in ok) {
      if (!any) any = $0
      if (preferred != "" && $2 == preferred && !on_preferred) on_preferred = $0
      if ($2 == default_branch && !on_default) on_default = $0
    }
    END {
      if (on_preferred) print on_preferred
      else if (on_default) print on_default
      else if (any) print any
    }'
