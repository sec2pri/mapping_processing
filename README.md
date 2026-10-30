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
| **[HMDB](datasources/hmdb/)** ([config](https://github.com/sec2pri/mapping_preprocessing/blob/main/datasources/hmdb/config)) | [CC0](https://hmdb.ca/about#compliance:~:text=international%20scientific%20conferences.-,Citing%20the%20HMDB,-HMDB%20is%20offered) | Wishart DS, Guo A, Oler E, Wang F, Anjum A, Peters H, Dizon R, Sayeeda Z, Tian S, Lee BL, Berjanskii M, Mah R, Yamamoto M, Jovel J, Torres-Calzada C, Hiebert-Giesbrecht M, Lui VW, Varshavi D, Varshavi D, Allen D, Arndt D, Khetarpal N, Sivakumaran A, Harford K, Sanford S, Yee K, Cao X, Budinski Z, Liigand J, Zhang L, Zheng J, Mandal R, Karu N, Dambrova M, Schiöth HB, Greiner R, Gautam V. HMDB 5.0: the Human Metabolome Database for 2022. Nucleic Acids Res. 2022 Jan 7;50(D1):D622-D631. doi: [10.1093/nar/gkab1062](https://doi.org/10.1093/nar/gkab1062). PMID: 34986597; PMCID: PMC8728138. <br /> [![HMDB Workflow](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hmdb.yml/badge.svg)](https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hmdb.yml) |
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
        A1["ChEBI (SDF Archive / FTP)"]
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
        C2["SDF Molecular Parser (ChEBI)"]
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
3. **`<SOURCE>_name2synonym.tsv`**: Primary entity names and associated synonyms.
   * *Header*: `primaryID\tname\tsynonym`
4. **`<SOURCE>_secID2priID.sssom.tsv`**: Standardized SSSOM mapping metadata file with explicit predicate mappings (`semapv:replace`).
5. **`<SOURCE>_secID2priID.bridge`**: Native BridgeDb tabular mapping file.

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

## 🚀 Create ID Mapping Files

Navigate to the directory where the compiled Java executable is located (`java/target`).

```shell
JAR_FILE="java/target/mapping-preprocessing-1.0.0-jar-with-dependencies.jar"
OUTPUT_DIR="datasources/chebi/recentData"
mkdir -p "$OUTPUT_DIR"

# 1) ChEBI Execution
RELEASE_NUMBER="247"
wget "[http://ftp.ebi.ac.uk/pub/databases/chebi/archive/rel$](http://ftp.ebi.ac.uk/pub/databases/chebi/archive/rel$){RELEASE_NUMBER}/SDF/chebi_3_stars.sdf.gz"
gunzip chebi_3_stars.sdf.gz
INPUT_FILE="chebi_3_stars.sdf"

java -cp "$JAR_FILE" org.sec2pri.chebi_sdf "$INPUT_FILE" "$OUTPUT_DIR"

# 2) HMDB Execution
INPUT_ZIP="datasources/hmdb/data/hmdb_metabolites.xml.zip"
HMDB_OUT="datasources/hmdb/recentData"
mkdir -p "$HMDB_OUT"

java -cp "$JAR_FILE" org.sec2pri.HmdbXml "$INPUT_ZIP" "$INPUT_ZIP" "$HMDB_OUT" "5.0" "2021-11-02" "[https://hmdb.ca/](https://hmdb.ca/)" "Ch"

# 3) NCBI Execution
NCBI_FILE="datasources/ncbi/data/gene_info"
NCBI_OUT="datasources/ncbi/recentData"
mkdir -p "$NCBI_OUT"

java -cp "$JAR_FILE" org.sec2pri.ncbi_txt "$NCBI_FILE" "$NCBI_OUT"
```

**`InputFile`:** The input file directory and file name:
* **ChEBI:** SDF download and unzipping.
* **HMDB:** XML archive download (or retrieval via `gdown`), streaming parsing per entry.
* **NCBI:** Tabular dataset download.

**`outputDir`:** The directory in which the output files will be saved.

---

## 📦 Releases

The mapping files are released and archived on [Zenodo](https://zenodo.org).
