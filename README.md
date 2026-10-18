# Mapping preprocessing

Java preprocessing for ChEBI, HMDB, HGNC, NCBI Gene and UniProt.

Each datasource writes:

- `<Source>_priIDs.tsv`: `primaryID`
- `<Source>_secID2priID.tsv`: `primaryID`, `secondaryID`
- `<Source>_name2synonym.tsv`: `primaryID`, `name`, `synonym`
- `<Source>_secID2priID.sssom.tsv`: SSSOM metadata plus `subject_id`, `subject_label`, `predicate_id`, `object_id`, `object_label`, `mapping_cardinality`
- `<Source>_secID2priID.bridge`: BridgeDb Derby mapping database

## Mapping logic

The SSSOM subject is the secondary identifier and the object is the current primary identifier. Cardinality is calculated over unique identifier pairs. `1:n` and `n:n` use `oboInOwl:consider`; `1:1` and `n:1` use `IAO:0100001`; withdrawn identifiers use `1:0` and `oboInOwl:consider`.

## Build

```bash
cd java
mvn clean package assembly:single
```

## Tests

```bash
java/test/run_smoke_tests.sh
```

The smoke tests compile all source files against local API stubs, execute all five parsers on small fixtures, validate the common TSV structures, and verify that every generated SSSOM file has the expected mapping columns.

## Configuration

Complete release-specific URLs/dates in each `datasources/<source>/config` before enabling periodic workflows. The ChEBI, NCBI and UniProt URLs are populated from the material used to build this package. HMDB and HGNC release URLs were not specified in the supplied scripts, so their config files contain explicit `SET_...` placeholders rather than guessed values.
