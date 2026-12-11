#!/usr/bin/env bash
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd)
stubs="$root/java/test/stubs"; classes="$root/java/test/classes"; fixtures="$root/java/test/fixtures"; output="$root/java/test/output"
rm -rf "$classes" "$output"; mkdir -p "$classes" "$output"
javac -d "$classes" $(find "$stubs" "$root/java/src" -name '*.java')
java -cp "$classes" org.sec2pri.ChebiSdf "$fixtures/chebi.sdf" "$output/chebi" 1 2026-01-01 test
java -cp "$classes" org.sec2pri.HmdbXml "$fixtures/hmdb/hmdb.xml" "$fixtures/hmdb/hmdb.xml" "$output/hmdb" 1 2026-01-01 test
grep -Fq 'Record last updated on: 2021-11-17 12:34:56 UTC' "$output/hmdb/HMDB_secID2priID.sssom.tsv"
java -cp "$classes" org.sec2pri.NcbiTxt "$fixtures/gene_history.gz" "$fixtures/gene_info.gz" "$output/ncbi" 1 2026-01-01 test
java -cp "$classes" org.sec2pri.HgncTxt "$fixtures/hgnc_withdrawn.tsv" "$fixtures/hgnc_complete.tsv" "$output/hgnc" 1 2026-01-01 test H
java -cp "$classes" org.sec2pri.UniProtTxt "$fixtures/uniprot.fasta" "$fixtures/delac_sp.txt" "$fixtures/sec_ac.txt" "$output/uniprot" 1 2026-01-01 test S
"$root/scripts/validate_outputs.sh" ChEBI "$output/chebi"
"$root/scripts/validate_outputs.sh" HMDB "$output/hmdb"
"$root/scripts/validate_outputs.sh" NCBI "$output/ncbi"
"$root/scripts/validate_outputs.sh" HGNC "$output/hgnc"
"$root/scripts/validate_outputs.sh" UniProt "$output/uniprot" true
echo 'All smoke tests passed.'
