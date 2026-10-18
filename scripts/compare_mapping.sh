#!/usr/bin/env bash
set -euo pipefail
old="$1"; new="$2"
[ -f "$old" ] || { echo 'Historical file absent; comparison skipped.'; exit 0; }
expected=$(printf 'primaryID\tsecondaryID')
[ "$(head -n1 "$old" | tr -d '\r')" = "$expected" ] || { echo 'Historical header mismatch'; exit 1; }
[ "$(head -n1 "$new" | tr -d '\r')" = "$expected" ] || { echo 'New header mismatch'; exit 1; }
for which in old new; do file="$old"; [ "$which" = new ] && file="$new"; tail -n+2 "$file" | tr -d '\r' | cut -f1,2 | sed '/^[[:space:]]*$/d' | sort -u > "mapping_${which}.txt"; done
comm -13 mapping_old.txt mapping_new.txt > added.txt
comm -23 mapping_old.txt mapping_new.txt > removed.txt
old_count=$(wc -l < mapping_old.txt | tr -d ' '); added=$(wc -l < added.txt | tr -d ' '); removed=$(wc -l < removed.txt | tr -d ' '); changed=$((added+removed))
rate=$(awk -v c="$changed" -v t="$old_count" 'BEGIN{if(t==0)printf "0.00";else printf "%.2f",100*c/t}')
echo "old=$old_count added=$added removed=$removed change=${rate}%"
