<h1 align="center">
  Processing Mapping Files for the Omics FixID Tool
</h1>

<p align="center">
  <b>Automated multi-source extraction, validation, and conversion of primary, secondary, withdrawn, and synonym identifier mappings for BridgeDb and SSSOM integration.</b>
</p>

<p align="center">
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/hmdb.yml?branch=main&label=HMDB%20Pipeline" alt="HMDB Workflow Status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/chebi.yml?branch=main&label=ChEBI%20Pipeline" alt="ChEBI Workflow Status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/hgnc.yml?branch=main&label=HGNC%20Pipeline" alt="HGNC Workflow Status"></a>
  <a href="https://img.shields.io/badge/Java-11-blue"><img src="https://img.shields.io/badge/Java-11-blue" alt="Java 11"></a>
  <a href="https://img.shields.io/badge/Formats-TSV%20%7C%20SSSOM%20%7C%20BridgeDb-green"><img src="https://img.shields.io/badge/Formats-TSV%20%7C%20SSSOM%20%7C%20BridgeDb-green" alt="Formats"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-Apache_2.0-blue.svg" alt="License"></a>
</p>

---

This repository contains the source code for data processing to create identifier (IDs) mapping files for secondary IDs (outdated/deprecated/split/merged). The source code and GitHub Actions pipelines automate the extraction, transformation, validation, and generation of secondary-to-primary identifier mapping files across major biological databases.

## 📊 Supported Datasources

| Datasource | License | Citation & Workflow Status |
| :--- | :--- | :--- |
| **[ChEBI](datasources/chebi/README.md)** ([config](datasources/chebi/config)) | [CC BY 4.0](datasources/chebi/LICENSE) | Hastings J, Owen G, Dekker A, et al. ChEBI in 2016: Improved services and an expanding collection of metabolites. Nucleic Acids Research. 2016 Jan;44(D1):D1214-9. DOI: [10.1093/nar/gkv1031](https://doi.org/10.1093/nar/gkv1031). PMID: 26467479; PMCID: PMC4702775. <br /> [![ChEBI Workflow](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/chebi.yml/badge.svg)](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/chebi.yml) |
| **[HMDB](datasources/hmdb/)** ([config](https://github.com/sec2pri/mapping_preprocessing/blob/main/datasources/hmdb/config)) | [CC BY-NC 4.0](https://www.hmdb.ca/about) | Wishart DS, Guo A, Oler E, Wang F, Anjum A, Peters H, Dizon R, Sayeeda Z, Tian S, Lee BL, Berjanskii M, Mah R, Yamamoto M, Jovel J, Torres-Calzada C, Hiebert-Giesbrecht M, Lui VW, Varshavi D, Varshavi D, Allen D, Arndt D, Khetarpal N, Sivakumaran A, Harford K, Sanford S, Yee K, Cao X, Budinski Z, Liigand J, Zhang L, Zheng J, Mandal R, Karu N, Dambrova M, Schiöth HB, Greiner R, Gautam V. HMDB 5.0: the Human Metabolome Database for 2022. Nucleic Acids Res. 2022 Jan 7;50(D1):D622-D631. doi: [10.1093/nar/gkab1062](https://doi.org/10.1093/nar/gkab1062). PMID: 34986597; PMCID: PMC8728138. <br /> [![HMDB Workflow](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hmdb.yml/badge.svg)](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hmdb.yml) |
| **[HGNC](datasources/hgnc/)** ([config](https://github.com/sec2pri/mapping_preprocessing/blob/main/datasources/hgnc/config)) | [link](https://www.genenames.org/about/license/) | Seal RL, Braschi B, Gray K, Jones TEM, Tweedie S, Haim-Vilmovsky L, Bruford EA. Genenames.org: the HGNC resources in 2023. Nucleic Acids Res. 2023 Jan 6;51(D1):D1003-D1009. doi: [10.1093/nar/gkac888](https://doi.org/10.1093/nar/gkac888). PMID: 36243972; PMCID: PMC9825485. <br /> [![HGNC Workflow](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hgnc.yml/badge.svg)](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hgnc.yml) |
| **[NCBI](datasources/ncbi/)** ([config](https://github.com/sec2pri/mapping_preprocessing/blob/main/datasources/ncbi/config)) | [link](https://www.ncbi.nlm.nih.gov/home/about/policies/) | Sayers EW, Bolton EE, Brister JR, Canese K, Chan J, Comeau DC, Connor R, Funk K, Kelly C, Kim S, Madej T, Marchler-Bauer A, Lanczycki C, Lathrop S, Lu Z, Thibaud-Nissen F, Murphy T, Phan L, Skripchenko Y, Tse T, Wang J, Williams R, Trawick BW, Pruitt KD, Sherry ST. Database resources of the national center for biotechnology information. Nucleic Acids Res. 2022 Jan 7;50(D1):D20-D26. doi: [10.1093/nar/gkab1112](https://doi.org/10.1093/nar/gkab1112). PMID: 34850941; PMCID: PMC8728269. <br /> [![NCBI Workflow](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/ncbi.yml/badge.svg)](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/ncbi.yml) |
| **[UniProt](datasources/uniprot/)** ([config](https://github.com/sec2pri/mapping_preprocessing/blob/main/datasources/uniprot/config)) | [CC BY 4.0](https://ftp.uniprot.org/pub/databases/uniprot/current_release/knowledgebase/complete/LICENSE) | UniProt Consortium. UniProt: the universal protein knowledgebase in 2021. Nucleic Acids Res. 2021 Jan 8;49(D1):D480-D489. doi: [10.1093/nar/gkaa1100](https://doi.org/10.1093/nar/gkaa1100). PMID: 33237286; PMCID: PMC7778908. <br /> [![UniProt Workflow](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/uniprot.yml/badge.svg)](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/uniprot.yml) |
| **[Wikidata](datasources/wikidata/)** ([config](https://github.com/sec2pri/mapping_preprocessing/blob/main/datasources/wikidata/config)) | [CC0](https://www.wikidata.org/wiki/Wikidata:Licensing) | Vrandecic, D., Krotzsch, M. Wikidata: a free collaborative knowledgebase. Communications of the ACM. 2014. doi: [10.1145/2629489](https://doi.org/10.1145/2629489). <br /> [![Wikidata Workflow](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/wikidata.yml/badge.svg)](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/wikidata.yml) |

You can access the executable libraries to create mapping files [here](https://github.com/sec2pri/mapping_preprocessing/releases).

---

## 🏗️ BridgeDb & SSSOM Preprocessing Architecture

The pipeline standardizes raw database exports across heterogenous source formats into structured, validated mapping files suitable for biological entity mapping tools (such as FixID and BridgeDb).

```mermaid
flowchart TD
    subgraph Ingestion["1. Multi-Source Ingestion Layer"]
        A1["ChEBI (TSV Flat Files / FTP)"]
        A2["HMDB (Large XML Archive / Google Drive via gdown)"]
        A3["HGNC (REST API / TSV Exports)"]
        A4["NCBI Gene (gene_info.gz / FTP)"]
        A5["UniProt (sec_ac.txt / DAT Flatfiles)"]
        A6["Wikidata (SPARQL Query Endpoint)"]
    end

    subgraph Monitoring["2. Automated Release Tracker"]
        B1["Puppeteer / Node Release Checker"]
        B2{"New Release Detected?"}
        B3["Create GitHub Issue Alert"]
    end

    subgraph Execution["3. Java Processing Engine (sec2pri)"]
        C1["StAX Streaming XML Parser (HmdbXml)"]
        C2["Flat File Parser (ChEBI)"]
        C3["Flatfile & Tabular Parsers (HGNC / NCBI / UniProt)"]
        C4["MappingData & OutputWriter Framework"]
    end

    subgraph Outputs["4. Standardized Deliverable Exports"]
        D1["[SOURCE]_priIDs.tsv<br/>(Active Primary Accessions)"]
        D2["[SOURCE]_secID2priID.tsv<br/>(Secondary-to-Primary & WITHDRAWN Mappings)"]
        D3["[SOURCE]_name2synonym.tsv<br/>(Primary Name & Synonym Annotations)"]
        D4["[SOURCE]_secID2priID.sssom.tsv<br/>(Simple Standard for Sharing Ontological Mappings)"]
        D5["[SOURCE]_secID2priID.bridge<br/>(BridgeDb Identifier Mapping Database)"]
    end

    subgraph Verification["5. Quality Control & Statistics"]
        E1["Header Integrity & Format Check"]
        E2["Regex Pattern & Prefixed ID Validation"]
        E3["Primary ID Consistency Cross-Check"]
        E4["Diff Percentage Stats vs Zenodo Baseline"]
        E5["GitHub Artifact Upload & Issue Update"]
    end

    A2 --> B1 --> B2
    B2 -->|Yes| B3
    B2 -->|No| C1
    A1 & A3 & A4 & A5 & A6 --> Execution
    C1 & C2 & C3 --> C4
    C4 --> Outputs
    Outputs --> Verification
```

### 📂 Output Standard Specifications

For every processed datasource (`<SOURCE>`), the pipeline enforces a strict header structure:

1. **`<SOURCE>_priIDs.tsv`**: List of all active primary identifiers.
   * *Header*: `primaryID`
2. **`<SOURCE>_secID2priID.tsv`**: Complete mapping from secondary/deprecated accessions to active primary accessions. Unreplaced withdrawn accessions are designated as `WITHDRAWN`.
   * *Header*: `primaryID\tsecondaryID`
3. **`<SOURCE>_name2synonym.tsv`**: Primary entity names and associated synonyms (HGNC and NCBI: `<SOURCE>_symbol2alias.tsv`).
   * *Header*: `primaryID\tname\tsynonym`
   * Names and synonyms are normalised in the same way for every source (`LabelText.java`), without changing their meaning or letter case: HTML entities are decoded (`&alpha;` → `α`, `&#177;` → `±`), simple formatting tags are removed (`<i>`, `<em>`, `<sup>`, `<sub>`, `<small>`, `<b>`, `<nowiki>`), zero-width characters and byte order marks are removed, and every run of whitespace, including non-breaking spaces, becomes one space, with none at the start or end. Synonyms that become identical, or equal to the name, are written once or left out. The SSSOM labels are normalised the same way.
4. **`<SOURCE>_secID2priID.sssom.tsv`**: Standardized SSSOM mapping metadata file with explicit predicate mappings (`IAO:0100001`, or `oboInOwl:consider` for split mappings).
   * IDs are CURIEs with Bioregistry prefixes that resolve through identifiers.org: `CHEBI`, `HGNC`, `HMDB`, `NCBIGene`, `UniProtKB` and `wikidata` (e.g. `NCBIGene:3`, `HMDB:HMDB0000001`). The plain TSV and `.bridge` files keep the IDs as the database writes them (`3`, `HMDB0000001`).
   * `mapping_set_id` is `https://w3id.org/sec2pri/mappings/<source>/<release date>` (Wikidata: `.../wikidata/<subset>/<date>`).
   * Withdrawn IDs without a replacement are written with the same predicate and `sssom:NoTermFound` as object (empty object label, cardinality `1:0`).
   * Mapping set metadata: `license` (from the source's config), `mapping_date` (the upstream release date), `publication_date` (the date the file was generated), `mapping_provider` (the source's `provider` URL), `mapping_set_description`, `mapping_set_version`, `mapping_tool` (this repository), `mapping_tool_version` (the Maven project version, from the JAR manifest) `creator_id` (ORCIDs: Tooba Abbassi-Daloii and Denise N. Slenter; for Wikidata in the reverse order), and `subject_source`/`object_source` (the database's Bioregistry entry, e.g. `bioregistry:chebi`) with the release as `subject_source_version`/`object_source_version`.
   * `mapping_justification` is `semapv:UnspecifiedMatching` for every mapping: the mappings come from the upstream databases' own records of merged, replaced and withdrawn IDs, and how each database decided them is not documented per mapping.
     > **Note:** the intended term is `semapv:BackgroundKnowledgeBasedMatching`. The released SSSOM schema (1.0.0) does not allow it yet; the development schema does. Change `MAPPING_JUSTIFICATION` in `OutputWriter.java` (and the smoke tests) to `semapv:BackgroundKnowledgeBasedMatching` when a new SSSOM release is available.
   * Mappings or withdrawn IDs that an upstream file lists more than once are written once.
5. **`<SOURCE>_secID2priID.bridge`**: Native BridgeDb tabular mapping file.
6. **`<SOURCE>_label_issues.tsv`**: Names and synonyms with problems that only the upstream source can fix; they are kept in the other files as they are. Issues: `unbalanced_brackets` (often a truncated name), `non_latin_script` (letters outside the Latin and Greek alphabets, e.g. a Cyrillic letter that looks Latin, or an alias in another language) and `unknown_html_entity`.
   * *Header*: `primaryID\tfield\tlabel\tissue`

---

## 🛠️ Contributing & Local Setup

If you wish to develop the code further, install the source code requiring Java 8 (or 11) as JRE (depending on the version used in [BridgeDb](https://github.com/bridgedb/BridgeDb)).

### Build from Command Line

```shell
sudo apt update
sudo apt install -y gh openjdk-11-jre-headless maven

gh repo clone sec2pri/mapping_preprocessing
cd mapping_preprocessing/java
mvn clean package assembly:single
cd ..
```

This will create an executable Java jar file called `mapping-preprocessing-1.0.0-jar-with-dependencies.jar` in the `java/target/` directory.

---

## ⬇️ Download Source Files

`scripts/download_source_files.sh` downloads the newest input files for one datasource into `datasources/<source>/data/`. Run it from the repository root for every datasource that can be downloaded:

```shell
for source in chebi hgnc ncbi uniprot wikidata; do
  bash scripts/download_source_files.sh "$source" || echo "Download failed for $source" >&2
done
```

The same loop as a single line: `for source in chebi hgnc ncbi uniprot wikidata; do bash scripts/download_source_files.sh "$source" || echo "Download failed for $source" >&2; done`

ChEBI is downloaded from its current release (https://ftp.ebi.ac.uk/pub/databases/chebi/flat_files/); the release number is read from the header of https://ftp.ebi.ac.uk/pub/databases/chebi/ontology/chebi.obo and saved in `datasources/chebi/data/release.txt`.

For UniProt, the release number and date are read from [reldate.txt](https://ftp.ebi.ac.uk/pub/databases/uniprot/current_release/knowledgebase/complete/reldate.txt) and saved in `datasources/uniprot/data/release.txt` and `release_date.txt`. The Swiss-Prot FASTA and `uniprot_sprot.dat.gz` are then checked against the MD5 checksums in [RELEASE.metalink](https://ftp.ebi.ac.uk/pub/databases/uniprot/current_release/knowledgebase/complete/RELEASE.metalink); if it does not match, the script stops and asks you to download again with `--force`.

If a local copy already exists, ChEBI, HGNC and UniProt files are only downloaded again when upstream has a newer version; otherwise the script prints `Up to date`. NCBI files change daily and are always downloaded. To download everything again regardless, add `--force`, for example `bash scripts/download_source_files.sh --force uniprot`.

Wikidata is queried with the SPARQL queries in `datasources/wikidata/queries/` (metabolites, human genes and human proteins) on the [QLever Wikidata endpoint](https://qlever.dev/wikidata), and each result is saved as `datasources/wikidata/data/<subset>.tsv`. QLever updates its index live, so the queries always run again and the query date is saved as the release date in `release_date.txt`; the description of the Wikidata dump behind the index is saved in `index.txt`.

HMDB is not included: its downloads need an active subscription, so put `hmdb_metabolites.zip` in `datasources/hmdb/data/` yourself.

---

## 🚀 Create ID Mapping Files

Run these commands from the repository root after building the JAR and downloading the source files. Each converter writes its output to `datasources/<source>/recentData/`.

### All datasources at once

```shell
bash scripts/run_mappings.sh all
```

To run a single datasource, replace `all` with `chebi`, `hmdb`, `hgnc`, `ncbi`, `uniprot` or `wikidata`. The script reads the provider and file names from `datasources/<source>/config`. For ChEBI, NCBI, UniProt and Wikidata it reads the release date (and for ChEBI and UniProt the release number) from the `release_date.txt` and `release.txt` files that the download script writes in `datasources/<source>/data/`. It skips any datasource whose input files are missing and prints a warning for it.

### Manual commands per datasource

Use these if you want to call a converter directly. Replace the placeholder values with the release information.

The `license` value in each `datasources/<source>/config` is passed to the converter with `-Dsec2pri.license=<URL>` and written to the SSSOM `license` field. Mapping sets inherit the license of their source data, so this must match the source's license. If it is empty, the SSSOM file gets no license line and the converter prints a warning.

```shell
JAR_FILE="java/target/mapping-preprocessing-1.0.0-jar-with-dependencies.jar"

# 1) ChEBI: <secondary_ids.tsv> <compounds.tsv> <names.tsv> <outputDir> <version> <date> <provider>
java -Dsec2pri.license="$(. datasources/chebi/config; echo "$license")" -cp "$JAR_FILE" org.sec2pri.ChebiTsv \
  datasources/chebi/data/secondary_ids.tsv datasources/chebi/data/compounds.tsv \
  datasources/chebi/data/names.tsv \
  datasources/chebi/recentData \
  "$(cat datasources/chebi/data/release.txt)" "$(cat datasources/chebi/data/release_date.txt)" \
  "https://ftp.ebi.ac.uk/pub/databases/chebi/flat_files/"

# 2) HMDB: <inputZip> <inputZip> <outputDir> <version> <date> <provider> <systemCode>
#    (place the subscription download in datasources/hmdb/data/ first)
java -Dsec2pri.license="$(. datasources/hmdb/config; echo "$license")" -cp "$JAR_FILE" org.sec2pri.HmdbXml \
  datasources/hmdb/data/hmdb_metabolites.zip datasources/hmdb/data/hmdb_metabolites.zip \
  datasources/hmdb/recentData \
  "5.0" "2021-11-17" "https://hmdb.ca/" "Ch"

# 3) HGNC: <withdrawnFile> <completeSetFile> <outputDir> <version> <date> <provider> <systemCode>
HGNC_DATE="YYYY-MM-DD"   # the date in the downloaded file names
java -Dsec2pri.license="$(. datasources/hgnc/config; echo "$license")" -cp "$JAR_FILE" org.sec2pri.HgncTxt \
  "datasources/hgnc/data/withdrawn_${HGNC_DATE}.txt" "datasources/hgnc/data/hgnc_complete_set_${HGNC_DATE}.txt" \
  datasources/hgnc/recentData \
  "$HGNC_DATE" "$HGNC_DATE" "https://www.genenames.org/download/archive/quarterly/tsv/" "H"

# 4) NCBI: <gene_history.gz> <gene_info.gz> <outputDir> <version> <date> <provider>
java -Dsec2pri.license="$(. datasources/ncbi/config; echo "$license")" -cp "$JAR_FILE" org.sec2pri.NcbiTxt \
  datasources/ncbi/data/gene_history.gz datasources/ncbi/data/gene_info.gz \
  datasources/ncbi/recentData \
  "current" "$(cat datasources/ncbi/data/release_date.txt)" "https://ftp.ncbi.nih.gov/gene/DATA/"

# 5) UniProt: <fasta[.gz]> <delac_sp.txt> <sec_ac.txt> <sprot.dat[.gz]> <outputDir> <version> <date> <provider> <systemCode>
java -Dsec2pri.license="$(. datasources/uniprot/config; echo "$license")" -cp "$JAR_FILE" org.sec2pri.UniProtTxt \
  datasources/uniprot/data/uniprot_sprot.fasta.gz datasources/uniprot/data/delac_sp.txt datasources/uniprot/data/sec_ac.txt \
  datasources/uniprot/data/uniprot_sprot.dat.gz \
  datasources/uniprot/recentData \
  "$(cat datasources/uniprot/data/release.txt)" "$(cat datasources/uniprot/data/release_date.txt)" \
  "https://ftp.ebi.ac.uk/pub/databases/uniprot/current_release/knowledgebase/complete/" "S"

# 6) Wikidata, once per subset (metabolites, gene, protein):
#    <queryResult.tsv> <subset> <outputDir> <version> <date> <provider> <systemCode>
WIKIDATA_DATE="$(cat datasources/wikidata/data/release_date.txt)"
for subset in metabolites gene protein; do
  java -Dsec2pri.license="$(. datasources/wikidata/config; echo "$license")" -cp "$JAR_FILE" org.sec2pri.WikidataTsv \
    "datasources/wikidata/data/$subset.tsv" "$subset" datasources/wikidata/recentData \
    "$WIKIDATA_DATE" "$WIKIDATA_DATE" "https://qlever.dev/api/wikidata" "Wd"
done
```

**Input files** (in `datasources/<source>/data/`):
* **ChEBI:** the `compounds.tsv`, `names.tsv` and `secondary_ids.tsv` flat files. Primary IDs, names and star ratings come from `compounds.tsv`, which lists every current entry, including entries without a structure; synonyms, IUPAC names, INNs, UniProt names and brand names come from `names.tsv`. Names use ChEBI's plain-text (`ascii_name`) form rather than its HTML-formatted form; formatting tags that ChEBI leaves in a few of those plain-text names are removed, while the few non-ASCII characters in them (mostly typographic hyphens and primes, occasionally arrows, minus signs or Greek letters) are kept as ChEBI writes them. Non-English and deprecated names are left out. The SSSOM `comment` column gives the star rating of each primary ID (3-star: manually annotated by the ChEBI team; 2-star: manually annotated by third parties; 1-star: preliminary, not yet curated), so you can filter on it.
* **HMDB:** the metabolites XML archive (zip), parsed one entry at a time.
* **HGNC:** the quarterly withdrawn and complete-set TSV files from the same date.
* **NCBI:** `gene_history.gz` and `gene_info.gz`.
* **UniProt:** the Swiss-Prot FASTA, the deleted-accessions list, the secondary-accessions list and the Swiss-Prot flat file `uniprot_sprot.dat.gz`. The secondary-accessions list covers all of UniProtKB, so the mappings include TrEMBL entries; the SSSOM `comment` column says whether each primary ID is from UniProtKB/Swiss-Prot (reviewed) or UniProtKB/TrEMBL (unreviewed), so you can filter on it. The name/synonym file is filled from the flat file for Swiss-Prot entries: the recommended protein name is the name, and alternative protein names, gene names, gene synonyms, ordered locus names, ORF names and EC numbers (as `EC 1.2.3.4`, including those of an entry's domains and chains) are synonyms. TrEMBL entries have no names.
* **Wikidata:** the tab-separated results of the three SPARQL queries; output files are named `Wikidata_<subset>_*`.

**`outputDir`:** The directory in which the output files will be saved.

### Validate and convert the SSSOM files

```shell
# Validate against the SSSOM schema with sssom-py (the database workflows run this too)
bash scripts/validate_sssom.sh datasources/*/recentData/*.sssom.tsv

# Convert to SSSOM RDF (Turtle, .ttl), OWL (RDF/XML, .owl) and SSSOM JSON (.json)
bash scripts/convert_sssom.sh converted datasources/*/recentData/*.sssom.tsv
```

Both scripts need [uv](https://docs.astral.sh/uv/), which runs a pinned version of sssom-py without installing it (set `SSSOM_PY_VERSION` to use another). `convert_sssom.sh` checks that every output file parses. In GitHub Actions, the **Convert SSSOM to RDF, OWL and JSON** workflow (`sssom2rdf.yml`) runs after each successful scheduled or manual database build on the default branch: it downloads that build's artifact, validates and converts its SSSOM files, and uploads the gzipped results (`.ttl.gz`, `.owl.gz`, `.json.gz` and the `.sssom.tsv.gz`) as `<source>_sssom_converted`. A mapping set is converted only when it changed since the last conversion: a checksum of the SSSOM files (without `publication_date`) and of the conversion scripts is stored as `<source>_sssom_checksum` and compared on the next run. Started manually, it converts the latest successful build of every source, or of one source; tick *force* to convert an unchanged mapping set again.

---

## 📦 Releases

The mapping files are released and archived on [Zenodo](https://zenodo.org).
