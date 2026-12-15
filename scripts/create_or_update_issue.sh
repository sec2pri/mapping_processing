#!/usr/bin/env bash
# Creates a GitHub issue from a template, or updates the body of the open issue that has
# the same title. Replaces JasonEtco/create-an-issue (with update_existing: true), which
# still runs on the deprecated Node.js 20, and reads the same templates:
#   ---
#   title: '{{ env.SOURCE }} mapping workflow failed'
#   labels: workflow failure, another label
#   ---
#   Body text; {{ env.NAME }} is replaced by the environment variable NAME.
#
# Usage: bash scripts/create_or_update_issue.sh <template.md>
# Needs gh with GH_TOKEN (issues: write) and GITHUB_REPOSITORY. Writes number=<issue number>
# to GITHUB_OUTPUT when that is set.
set -euo pipefail

if [ "$#" -ne 1 ] || [ ! -s "$1" ]; then
  echo "Usage: $0 <template.md>" >&2
  exit 2
fi
template="$1"
repo="${GITHUB_REPOSITORY:?GITHUB_REPOSITORY is not set}"

# {{ env.NAME }} -> value of NAME (empty if unset), as create-an-issue does.
rendered=$(perl -pe 's/\{\{\s*env\.(\w+)\s*\}\}/$ENV{$1} \/\/ ""/ge' "$template")

# Front matter: the lines between a first-line --- and the next ---. A later --- in the
# body (a horizontal rule) is kept.
front=$(printf '%s\n' "$rendered" | awk 'NR == 1 && /^---[[:space:]]*$/ { f = 1; next } f && /^---[[:space:]]*$/ { exit } f')
body=$(printf '%s\n' "$rendered" | awk 'NR == 1 && /^---[[:space:]]*$/ { f = 1; next } f == 1 && /^---[[:space:]]*$/ { f = 2; next } f != 1')

unquote() { sed -E "s/^[[:space:]]+//; s/[[:space:]]+\$//; s/^'(.*)'\$/\\1/; s/^\"(.*)\"\$/\\1/"; }
title=$(printf '%s\n' "$front" | sed -n 's/^title:[[:space:]]*//p' | head -n 1 | unquote)
labels=$(printf '%s\n' "$front" | sed -n 's/^labels:[[:space:]]*//p' | head -n 1)
if [ -z "$title" ]; then
  echo "ERROR: no title in the front matter of $template" >&2
  exit 1
fi
# Comma-separated labels -> JSON array of trimmed, non-empty names.
labels_json=$(printf '%s' "$labels" | tr ',' '\n' | unquote | jq -R . | jq -sc 'map(select(length > 0))')

# The open issue (not pull request) with exactly this title, if any.
number=$(gh api --paginate "repos/$repo/issues?state=open&per_page=100" |
  jq -s -r --arg title "$title" \
    'add // [] | map(select((.pull_request | not) and .title == $title)) | .[0].number // empty')

if [ -n "$number" ]; then
  jq -n --arg body "$body" '{body: $body}' |
    gh api --method PATCH "repos/$repo/issues/$number" --input - --jq '.html_url' >/dev/null
  echo "Updated issue #$number: $title"
else
  # The REST API creates labels that do not exist yet (gh issue create would refuse them).
  number=$(jq -n --arg title "$title" --arg body "$body" --argjson labels "$labels_json" \
      '{title: $title, body: $body, labels: $labels}' |
    gh api --method POST "repos/$repo/issues" --input - --jq '.number')
  echo "Created issue #$number: $title"
fi

if [ -n "${GITHUB_OUTPUT:-}" ]; then
  echo "number=$number" >> "$GITHUB_OUTPUT"
fi
