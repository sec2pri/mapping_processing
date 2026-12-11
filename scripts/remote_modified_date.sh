#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -eq 0 ]; then
  echo "Usage: $0 <url> [<url> ...]" >&2
  exit 2
fi

latest_date=""
for url in "$@"; do
  if ! headers=$(curl --fail --location --silent --show-error --head \
    --retry 5 --retry-delay 2 --retry-all-errors "$url"); then
    echo "WARNING: Could not retrieve upstream modification metadata for $url." >&2
    exit 1
  fi
  last_modified=$(
    printf '%s\n' "$headers" |
      awk 'BEGIN { IGNORECASE = 1 } /^Last-Modified:/ { sub(/^[^:]*:[[:space:]]*/, ""); value = $0 } END { if (value != "") print value }'
  )

  if [ -z "$last_modified" ]; then
    echo "WARNING: Upstream file does not provide a Last-Modified date: $url" >&2
    exit 1
  fi

  if ! modified_date=$(date -u -d "$last_modified" +%F); then
    echo "WARNING: Invalid upstream Last-Modified timestamp for $url: $last_modified" >&2
    exit 1
  fi

  if [[ "$modified_date" > "$latest_date" ]]; then
    latest_date="$modified_date"
  fi
done

printf '%s\n' "$latest_date"
