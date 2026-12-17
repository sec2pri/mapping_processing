#!/usr/bin/env bash
# Smoke tests: run every converter on the tiny fixtures in java/test/fixtures and check
# the outputs with scripts/validate_outputs.sh plus a few content checks.
#   bash java/test/run_smoke_tests.sh            compile against small BridgeDb/Derby stubs
#                                                (fast, no Maven download needed)
#   bash java/test/run_smoke_tests.sh <jar>      use a built jar-with-dependencies instead,
#                                                so the real BridgeDb/Derby code is exercised
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
stubs="$root/java/test/stubs"; fixtures="$root/java/test/fixtures"; output="$root/java/test/output"
license=https://example.org/test-license
provider=https://example.org/test-provider/
rm -rf "$output"; mkdir -p "$output/gz"
if [ $# -ge 1 ]; then
  [ -s "$1" ] || { echo "JAR not found: $1" >&2; exit 1; }
  classes="$1"
  echo "Smoke tests against $classes"
else
  classes="$root/java/test/classes"
  rm -rf "$classes"; mkdir -p "$classes"
  mapfile -t sources < <(find "$stubs" "$root/java/src" -name '*.java')
  javac --release 11 -Xlint:all -d "$classes" "${sources[@]}"
  echo "Smoke tests against stubs"
fi

# NCBI reads gzip input; *.gz is gitignored, so the fixtures are stored plain and gzipped here.
gzip -c "$fixtures/gene_history" > "$output/gz/gene_history.gz"
gzip -c "$fixtures/gene_info" > "$output/gz/gene_info.gz"

run() { java -Dsec2pri.license="$license" -cp "$classes" "$@"; }
run org.sec2pri.ChebiTsv "$fixtures/chebi_secondary_ids.tsv" "$fixtures/chebi_compounds.tsv" "$fixtures/chebi_names.tsv" "$output/chebi" 1 2026-01-01 "$provider"
run org.sec2pri.HmdbXml "$fixtures/hmdb/hmdb.xml" "$fixtures/hmdb/hmdb.xml" "$output/hmdb" 1 2026-01-01 "$provider"
run org.sec2pri.NcbiTxt "$output/gz/gene_history.gz" "$output/gz/gene_info.gz" "$output/ncbi" 1 2026-01-01 "$provider"
run org.sec2pri.HgncTxt "$fixtures/hgnc_withdrawn.tsv" "$fixtures/hgnc_complete.tsv" "$output/hgnc" 1 2026-01-01 "$provider" H
run org.sec2pri.UniProtTxt "$fixtures/uniprot.fasta" "$fixtures/delac_sp.txt" "$fixtures/sec_ac.txt" "$fixtures/uniprot_sprot.dat" "$output/uniprot" 1 2026-01-01 "$provider" S
run org.sec2pri.WikidataTsv "$fixtures/wikidata.tsv" metabolites "$output/wikidata" 2026-01-01 2026-01-01 "$provider" Wd

bash "$root/scripts/validate_outputs.sh" ChEBI "$output/chebi"
bash "$root/scripts/validate_outputs.sh" HMDB "$output/hmdb"
bash "$root/scripts/validate_outputs.sh" NCBI "$output/ncbi"
bash "$root/scripts/validate_outputs.sh" HGNC "$output/hgnc"
bash "$root/scripts/validate_outputs.sh" UniProt "$output/uniprot"
bash "$root/scripts/validate_outputs.sh" Wikidata_metabolites "$output/wikidata"

fail() { echo "FAIL: $*" >&2; exit 1; }
grep -q $'CHEBI:15377\tCHEBI:42857' "$output/chebi/ChEBI_secID2priID.tsv" || fail 'ChEBI secondary_ids.tsv pair missing'
# Every ChEBI mapping states the star rating of its primary ID.
chebi_sssom="$output/chebi/ChEBI_secID2priID.sssom.tsv"
grep -q $'^CHEBI:42857\t.*\tCHEBI:15377\t.*ChEBI 3-star' "$chebi_sssom" || fail 'ChEBI 3-star comment missing'
grep -q $'^CHEBI:100\t.*\tCHEBI:99\t.*ChEBI 2-star' "$chebi_sssom" || fail 'ChEBI 2-star comment missing'
# CHEBI:123456 is an entry without a structure; it is still in compounds.tsv with its rating.
grep -q $'^CHEBI:7\t.*\tCHEBI:123456\t.*ChEBI 2-star' "$chebi_sssom" || fail 'ChEBI star from compounds.tsv missing'
# A compounds.tsv record split over two lines (quoted line break) must still be read.
# Names from compounds.tsv (ASCII form) and English, non-deprecated synonyms from names.tsv,
# also for entries without a structure; names of IDs that are not in compounds.tsv are ignored.
chebi_names=$(tail -n +2 "$output/chebi/ChEBI_name2synonym.tsv" | tr -d '\r' | sort)
expected_chebi=$(printf '%s\n' $'CHEBI:123456\tno structure\tstructureless syn' $'CHEBI:15377\twater\tH2O' $'CHEBI:15377\twater\toxidane' $'CHEBI:15377\twater\tdihydrogen oxide' | sort)
[ "$chebi_names" = "$expected_chebi" ] || { printf '%s\n' "$chebi_names" >&2; fail 'ChEBI names differ from the expected rows'; }
grep -q $'^CHEBI:123456$' "$output/chebi/ChEBI_priIDs.tsv" || fail 'ChEBI entry without structure missing from primary IDs'
grep -q $'^CHEBI:4243\t.*\tCHEBI:4242\t.*ChEBI 1-star' "$chebi_sssom" || fail 'ChEBI 1-star comment (multi-line record) missing'
grep -Fq 'Record last updated on: 2021-11-17 12:34:56 UTC' "$output/hmdb/HMDB_secID2priID.sssom.tsv" || fail 'HMDB record date missing'
# UniProt keeps all of UniProtKB; each pair says whether its primary ID is Swiss-Prot or TrEMBL.
grep -q $'^UniProtKB:QOLD1\t.*\tUniProtKB:P12345\t.*UniProtKB/Swiss-Prot' "$output/uniprot/UniProt_secID2priID.sssom.tsv" || fail 'UniProt Swiss-Prot comment missing'
grep -q $'^UniProtKB:QOLD2\t.*\tUniProtKB:A0A000TEST1\t.*UniProtKB/TrEMBL' "$output/uniprot/UniProt_secID2priID.sssom.tsv" || fail 'UniProt TrEMBL comment missing'
# Swiss-Prot names from uniprot_sprot.dat: recommended name as name, other names and genes as synonyms;
# EC numbers (also from sub-chains) as "EC x.x.x.x"; sub-chain names and entries missing from the FASTA are left out.
uniprot_names="$output/uniprot/UniProt_name2synonym.tsv"
expected_names=$(printf 'P12345\tTest protein alpha\t%s\n' TPA 'EC 1.2.3.4' 'Old test protein' CD999 'EC 5.6.7.8' TPA1 TPX TPY TPA2)
[ "$(tail -n +2 "$uniprot_names" | tr -d '\r')" = "$expected_names" ] || { cat "$uniprot_names" >&2; fail 'UniProt names differ from the expected rows'; }
# Labels are normalised (entities decoded, formatting tags, zero-width and extra spaces removed);
# labels that become equal are written once, a synonym equal to the name is dropped.
wd_names=$(tail -n +2 "$output/wikidata/Wikidata_metabolites_name2synonym.tsv" | tr -d '\r' | cut -f3 | sort)
expected_wd=$(printf '%s\n' 'H2O' 'dihydrogen monoxide' '(±)-water' 'N-water' 'Сiprofloxacin' '(truncated water' | sort)
[ "$wd_names" = "$expected_wd" ] || { printf '%s\n' "$wd_names" >&2; fail 'Wikidata labels not normalised as expected'; }
# Problems only upstream can fix are kept, and listed in the label-issue report.
wd_issues="$output/wikidata/Wikidata_metabolites_label_issues.tsv"
grep -q $'^Q283\tsynonym\t(truncated water\tunbalanced_brackets$' "$wd_issues" || fail 'truncated label not reported'
grep -q $'^Q283\tsynonym\tСiprofloxacin\tnon_latin_script$' "$wd_issues" || fail 'look-alike letters not reported'
[ "$(tail -n +2 "$wd_issues" | wc -l | tr -d ' ')" = 2 ] || { cat "$wd_issues" >&2; fail 'unexpected label issues reported'; }
# Duplicate query rows (one per alias) must give one mapping pair.
[ "$(grep -c 'Q999999999' "$output/wikidata/Wikidata_metabolites_secID2priID.tsv")" = 1 ] || fail 'Wikidata pair not deduplicated'
# SSSOM: IDs are CURIEs with a declared prefix, the mapping set ID is a URI. Plain files keep
# the IDs as the database writes them (HMDB0000001, not HMDB:HMDB0000001).
check_curies() {  # <sssom file> <prefix> <expansion>
  grep -Fxq "#   $2: '$3'" "$1" || fail "prefix $2 not declared in $1"
  grep -q '^# mapping_set_id: https://w3id.org/sec2pri/mappings/' "$1" || fail "mapping_set_id is not a URI in $1"
  awk -F'\t' -v p="$2:" '!/^#/ && $1 != "subject_id" && (index($1, p) != 1 || ($5 != "sssom:NoTermFound" && index($5, p) != 1)) { bad++ } END { exit bad > 0 }' "$1" \
    || fail "IDs without the $2: prefix in $1"
}
check_curies "$output/chebi/ChEBI_secID2priID.sssom.tsv" CHEBI https://identifiers.org/CHEBI:
check_curies "$output/hgnc/HGNC_secID2priID.sssom.tsv" HGNC https://identifiers.org/hgnc:
check_curies "$output/hmdb/HMDB_secID2priID.sssom.tsv" HMDB https://identifiers.org/hmdb:
check_curies "$output/ncbi/NCBI_secID2priID.sssom.tsv" NCBIGene https://identifiers.org/ncbigene:
check_curies "$output/uniprot/UniProt_secID2priID.sssom.tsv" UniProtKB https://identifiers.org/uniprot:
check_curies "$output/wikidata/Wikidata_metabolites_secID2priID.sssom.tsv" wikidata https://identifiers.org/wikidata:
grep -Fxq '# subject_source: bioregistry:chebi' "$output/chebi/ChEBI_secID2priID.sssom.tsv" || fail 'ChEBI subject_source is not bioregistry:chebi'
grep -q '^# mapping_set_id: https://w3id.org/sec2pri/mappings/wikidata/metabolites/2026-01-01$' "$output/wikidata/Wikidata_metabolites_secID2priID.sssom.tsv" \
  || fail 'Wikidata mapping_set_id not per subset'
grep -q $'^HMDB1\tHMDB0$' "$output/hmdb/HMDB_secID2priID.tsv" || fail 'HMDB plain IDs should have no HMDB: prefix'
# Upstream duplicates (QOLD1->P12345 and withdrawn DEAD1 are listed twice) are written once.
[ "$(grep -c $'^P12345\tQOLD1$' "$output/uniprot/UniProt_secID2priID.tsv")" = 1 ] || fail 'UniProt duplicate pair not removed'
[ "$(grep -c $'^WITHDRAWN\tDEAD1$' "$output/uniprot/UniProt_secID2priID.tsv")" = 1 ] || fail 'UniProt duplicate withdrawn ID not removed'
grep -q $'^UniProtKB:QOLD1\t.*\t1:1\t' "$output/uniprot/UniProt_secID2priID.sssom.tsv" || fail 'duplicate pair changed the cardinality'
# Every SSSOM mapping has the mapping_justification column.
# TODO: expect semapv:BackgroundKnowledgeBasedMatching once a new SSSOM release allows it
# (see OutputWriter.MAPPING_JUSTIFICATION); SSSOM 1.0 does not.
for sssom in "$output"/*/*.sssom.tsv; do
  awk -F'\t' '!/^#/ { if ($1 == "subject_id") { if ($7 != "mapping_justification") bad++ } else if ($7 != "semapv:UnspecifiedMatching") bad++ } END { exit bad > 0 }' "$sssom" \
    || fail "mapping_justification missing in $sssom"
done
# Every SSSOM file must carry the license passed with -Dsec2pri.license.
for sssom in "$output"/*/*.sssom.tsv; do
  grep -Fxq "# license: $license" "$sssom" || fail "license line missing in $sssom"
done
# Withdrawn IDs without replacement: the normal predicate with sssom:NoTermFound and no object label.
grep -q $'^UniProtKB:DEAD1\t[^\t]*\tIAO:0100001\tterm replaced by\tsssom:NoTermFound\t\t[^\t]*\t1:0\t' "$output/uniprot/UniProt_secID2priID.sssom.tsv" \
  || fail 'withdrawn ID not written as term replaced by sssom:NoTermFound'
# Mapping set metadata: provider, description, tool and publication date.
for sssom in "$output"/*/*.sssom.tsv; do
  grep -Fxq "# mapping_provider: $provider" "$sssom" || fail "mapping_provider missing in $sssom"
  grep -q '^# mapping_set_description: Secondary .* release ' "$sssom" || fail "mapping_set_description missing in $sssom"
  grep -Fxq '# mapping_tool: https://github.com/sec2pri/mapping_preprocessing' "$sssom" || fail "mapping_tool missing in $sssom"
  # Creators: Denise N. Slenter first for Wikidata, Tooba Abbassi-Daloii first for the other sources.
  case "$sssom" in */Wikidata_*) first=0000-0001-8449-1318 second=0000-0002-4904-3269 ;; *) first=0000-0002-4904-3269 second=0000-0001-8449-1318 ;; esac
  [ "$(grep -A2 '^# creator_id:$' "$sssom" | tail -n 2 | tr -d '\r')" = "$(printf '#   - orcid:%s\n#   - orcid:%s' "$first" "$second")" ] \
    || fail "creator_id missing or in the wrong order in $sssom"
  grep -Fxq '#   orcid: https://orcid.org/' "$sssom" || fail "orcid prefix missing in $sssom"
  # Subject and object source: the database's Bioregistry entry, with the release as version.
  for side in subject object; do
    grep -q "^# ${side}_source: bioregistry:[a-z]*$" "$sssom" || fail "${side}_source missing in $sssom"
    grep -q "^# ${side}_source_version: '.*'$" "$sssom" || fail "${side}_source_version missing in $sssom"
  done
  grep -Fxq '#   bioregistry: https://bioregistry.io/registry/' "$sssom" || fail "bioregistry prefix missing in $sssom"
  grep -q "^# publication_date: '[0-9]\{4\}-[0-9]\{2\}-[0-9]\{2\}'$" "$sssom" || fail "publication_date missing in $sssom"
  # The version comes from the JAR manifest, so it is only there when testing the JAR.
  if [ $# -ge 1 ]; then grep -q "^# mapping_tool_version: '" "$sssom" || fail "mapping_tool_version missing in $sssom"; fi
done
# Splitting for sssom-py (validate_sssom.sh, convert_sssom.sh), with parts of 2 mappings instead
# of 100,000: every part has the full header, at most 2 mappings, and together the parts hold
# every mapping in order. A file within the limit is used as it is.
header() { awk '/^#/ && !seen { print; next } !seen { print; seen = 1 }' "$1"; }
body() { awk '/^#/ && !seen { next } !seen { seen = 1; next } { print }' "$1"; }
for sssom in "$output"/*/*.sssom.tsv; do
  split_dir="$output/split/$(basename "$sssom" .sssom.tsv)"
  rows=$(body "$sssom" | wc -l)
  [ "$(bash "$root/scripts/split_sssom.sh" "$sssom" "$split_dir" "$rows")" = "$sssom" ] \
    || fail "split_sssom.sh split $sssom, which is within the limit"
  [ "$rows" -gt 2 ] || continue
  mapfile -t parts < <(bash "$root/scripts/split_sssom.sh" "$sssom" "$split_dir" 2 2>/dev/null)
  [ "${#parts[@]}" -eq $(( (rows + 1) / 2 )) ] || fail "split_sssom.sh: wrong number of parts for $sssom"
  for part in "${parts[@]}"; do
    [ "$(header "$part")" = "$(header "$sssom")" ] || fail "split_sssom.sh: header differs in $part"
    [ "$(body "$part" | wc -l)" -le 2 ] || fail "split_sssom.sh: more than 2 mappings in $part"
  done
  [ "$(for part in "${parts[@]}"; do body "$part"; done)" = "$(body "$sssom")" ] \
    || fail "split_sssom.sh: the parts of $sssom do not hold all its mappings"
done
echo 'All smoke tests passed.'
