<h1 align="center">
  Processing Mapping Files for the Omics FixID Tool
</h1>

<p align="center">
  <b>Automated multi-source extraction, validation, and conversion of primary, secondary, withdrawn, and synonym identifier mappings for BridgeDb and SSSOM integration.</b>
</p>

<p align="center">
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/chebi.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/chebi.yml?branch=main&label=ChEBI" alt="ChEBI pipeline status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hmdb.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/hmdb.yml?branch=main&label=HMDB" alt="HMDB pipeline status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/hgnc.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/hgnc.yml?branch=main&label=HGNC" alt="HGNC pipeline status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/ncbi.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/ncbi.yml?branch=main&label=NCBI" alt="NCBI pipeline status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/uniprot.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/uniprot.yml?branch=main&label=UniProt" alt="UniProt pipeline status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/wikidata.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/wikidata.yml?branch=main&label=Wikidata" alt="Wikidata pipeline status"></a>
</p>

<p align="center">
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/build.yml?branch=main&label=Build%20and%20code%20quality" alt="Build and code quality status"></a>
  <a href="https://github.com/sec2pri/mapping_preprocessing/actions/workflows/sssom2rdf.yml"><img src="https://img.shields.io/github/actions/workflow/status/sec2pri/mapping_preprocessing/sssom2rdf.yml?branch=main&label=SSSOM%20conversion" alt="SSSOM conversion status"></a>
  <a href="java/pom.xml"><img src="https://img.shields.io/badge/Java-11%2B-blue" alt="Java 11+"></a>
  <a href="#-output-standard-specifications"><img src="https://img.shields.io/badge/Formats-TSV%20%7C%20SSSOM%20%7C%20BridgeDb-green" alt="Formats"></a>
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

![Overview of the sec2pri mapping pipeline: release tracking, source download, Java converters, output files, quality control and SSSOM conversion](docs/pipeline.svg)

The diagram source is [docs/pipeline.mmd](docs/pipeline.mmd) (Mermaid). After a change, export it again from the repository root: `npx -y -p @mermaid-js/mermaid-cli mmdc -i docs/pipeline.mmd -o docs/pipeline.svg`.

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
   * Mapping set metadata: `license` (from the source's config), `mapping_date` (the upstream release date), `publication_date` (the date the file was generated), `mapping_provider` (the source's `provider` URL), `mapping_set_description`, `mapping_set_version`, `mapping_tool` (this repository), `mapping_tool_version` (the Maven project version, from the JAR manifest), `creator_id`, and `subject_source`/`object_source` (the database's Bioregistry entry, e.g. `bioregistry:chebi`) with the release as `subject_source_version`/`object_source_version`.
   * `mapping_justification` is `semapv:UnspecifiedMatching` for every mapping: the mappings come from the upstream databases' own records of merged, replaced and withdrawn IDs, and how each database decided them is not documented per mapping.
     > **Note:** the intended term is `semapv:BackgroundKnowledgeBasedMatching`. The released SSSOM schema (1.0.0) does not allow it yet; the development schema does. Change `MAPPING_JUSTIFICATION` in `OutputWriter.java` (and the smoke tests) to `semapv:BackgroundKnowledgeBasedMatching` when a new SSSOM release is available.
   * Mappings or withdrawn IDs that an upstream file lists more than once are written once.
5. **`<SOURCE>_secID2priID.bridge`**: Native BridgeDb tabular mapping file.
6. **`<SOURCE>_label_issues.tsv`**: Names and synonyms with problems that only the upstream source can fix; they are kept in the other files as they are. Issues: `unbalanced_brackets` (often a truncated name), `non_latin_script` (letters outside the Latin and Greek alphabets, e.g. a Cyrillic letter that looks Latin, or an alias in another language) and `unknown_html_entity`.
   * *Header*: `primaryID\tfield\tlabel\tissue`

---

## 🛠️ Contributing & Local Setup

Building the code needs a Java Development Kit (JDK) 11 or newer and Maven. The code is compiled for Java 11, the version [BridgeDb](https://github.com/bridgedb/BridgeDb) 3.x is built and tested with; the build workflow tests it on Java 11, 17, 21 and 25.

### Build from Command Line

```shell
sudo apt update
sudo apt install -y gh curl openjdk-11-jdk-headless maven
curl -LsSf https://astral.sh/uv/install.sh | sh   # uv, for validating and converting the SSSOM files

gh repo clone sec2pri/mapping_preprocessing
cd mapping_preprocessing
mvn clean package
```

Run this, like all other commands in this README, from the repository root: the `pom.xml` there builds the project in `java/`. This will create an executable Java jar file called `mapping-preprocessing-1.0.0-jar-with-dependencies.jar` in the `java/target/` directory. On Windows, run the scripts in Git Bash.

### Test your changes

```shell
bash java/test/run_smoke_tests.sh                     # converters compiled against stand-ins for BridgeDb, in seconds
bash java/test/run_smoke_tests.sh java/target/mapping-preprocessing-1.0.0-jar-with-dependencies.jar   # the built JAR
```

The smoke tests run each converter on the small input files in `java/test/fixtures/` and check the output files and SSSOM metadata. The build workflow runs both on every pull request, on Java 11, 17, 21 and 25, and also checks the shell scripts with ShellCheck and the workflows with actionlint.

---

## ⬇️ Download Source Files

`scripts/download_source_files.sh` downloads the newest input files for one datasource into `datasources/<source>/data/`. Run it from the repository root for every datasource that can be downloaded:

```shell
for source in chebi hgnc ncbi uniprot wikidata; do
  bash scripts/download_source_files.sh "$source" || echo "Download failed for $source" >&2
done
```

The same loop as a single line: `for source in chebi hgnc ncbi uniprot wikidata; do bash scripts/download_source_files.sh "$source" || echo "Download failed for $source" >&2; done`

- **ChEBI** is downloaded from its current release (https://ftp.ebi.ac.uk/pub/databases/chebi/flat_files/); the release number is read from the header of https://ftp.ebi.ac.uk/pub/databases/chebi/ontology/chebi.obo and saved in `datasources/chebi/data/release.txt`.
- **HGNC**: the newest quarterly release that has both `hgnc_complete_set_<date>.txt` and `withdrawn_<date>.txt` is downloaded from the HGNC archive (`hgnc/archive/archive/quarterly/tsv/` in HGNC's public Google Cloud Storage bucket) to `datasources/hgnc/data/`; the date in the file names is the release date.
- **NCBI**: `gene_history.gz` and `gene_info.gz` are downloaded from https://ftp.ncbi.nih.gov/gene/DATA/, and the most recent last-modified date of the two on the NCBI server is saved as the release date in `datasources/ncbi/data/release_date.txt`. NCBI updates these files daily, so they are always downloaded again.
- **UniProt**: the release number and date are read from [reldate.txt](https://ftp.ebi.ac.uk/pub/databases/uniprot/current_release/knowledgebase/complete/reldate.txt) and saved in `datasources/uniprot/data/release.txt` and `release_date.txt`. The Swiss-Prot FASTA and `uniprot_sprot.dat.gz` are then checked against the MD5 checksums in [RELEASE.metalink](https://ftp.ebi.ac.uk/pub/databases/uniprot/current_release/knowledgebase/complete/RELEASE.metalink); if it does not match, the script stops and asks you to download again with `--force`.
- **Wikidata** is queried with the SPARQL queries in `datasources/wikidata/queries/` (metabolites, human genes and human proteins) on the [QLever Wikidata endpoint](https://qlever.dev/wikidata), and each result is saved as `datasources/wikidata/data/<subset>.tsv`. QLever updates its index live, so the queries always run again and the query date is saved as the release date in `release_date.txt`; the description of the Wikidata dump behind the index is saved in `index.txt`, and the date of that dump in `dump_date.txt`. The dump date is shown in the GitHub Actions run summary and added to the `mapping_set_description` of the SSSOM files.
- **HMDB** is not included: its downloads need an active subscription, so put `hmdb_metabolites.zip` in `datasources/hmdb/data/` yourself.

If a local copy already exists, ChEBI, HGNC and UniProt files are only downloaded again when upstream has a newer version; otherwise the script prints `Up to date`. To download everything again regardless, add `--force`, for example `bash scripts/download_source_files.sh --force uniprot`.

---

## 🚀 Create ID Mapping Files

Run all commands from the repository root. Each converter writes its output to `datasources/<source>/recentData/`.

### Full pipeline

```shell
mvn clean package                    # build the JAR (java/target/)
for source in chebi hgnc ncbi uniprot wikidata; do
  bash scripts/download_source_files.sh "$source" || echo "Download failed for $source" >&2
done                                 # HMDB: put hmdb_metabolites.zip in datasources/hmdb/data/ yourself
bash scripts/run_mappings.sh all     # convert every datasource
bash scripts/validate_sssom.sh datasources/*/recentData/*.sssom.tsv
```

### Run the converters

```shell
bash scripts/run_mappings.sh all
```

To run a single datasource, replace `all` with `chebi`, `hmdb`, `hgnc`, `ncbi`, `uniprot` or `wikidata`. The script reads the provider, license and file names from `datasources/<source>/config`. For ChEBI, NCBI, UniProt and Wikidata it reads the release date (and for ChEBI and UniProt the release number) from the `release_date.txt` and `release.txt` files that the download script writes in `datasources/<source>/data/`. It skips any datasource whose input files are missing and prints a warning for it.

### Input files

Each converter reads these files from `datasources/<source>/data/`:

* **ChEBI:** the `compounds.tsv`, `names.tsv` and `secondary_ids.tsv` flat files. Primary IDs, names and star ratings come from `compounds.tsv`, which lists every current entry, including entries without a structure; synonyms, IUPAC names, INNs, UniProt names and brand names come from `names.tsv`. Names use ChEBI's plain-text (`ascii_name`) form rather than its HTML-formatted form; formatting tags that ChEBI leaves in a few of those plain-text names are removed, while the few non-ASCII characters in them (mostly typographic hyphens and primes, occasionally arrows, minus signs or Greek letters) are kept as ChEBI writes them. Non-English and deprecated names are left out. The SSSOM `comment` column gives the star rating of each primary ID (3-star: manually annotated by the ChEBI team; 2-star: manually annotated by third parties; 1-star: preliminary, not yet curated), so you can filter on it.
* **HMDB:** the metabolites XML archive (zip), parsed one entry at a time.
* **HGNC:** the quarterly withdrawn and complete-set TSV files from the same date.
* **NCBI:** `gene_history.gz` and `gene_info.gz`.
* **UniProt:** the Swiss-Prot FASTA, the deleted-accessions list, the secondary-accessions list and the Swiss-Prot flat file `uniprot_sprot.dat.gz`. The secondary-accessions list covers all of UniProtKB, so the mappings include TrEMBL entries; the SSSOM `comment` column says whether each primary ID is from UniProtKB/Swiss-Prot (reviewed) or UniProtKB/TrEMBL (unreviewed), so you can filter on it. The name/synonym file is filled from the flat file for Swiss-Prot entries: the recommended protein name is the name, and alternative protein names, gene names, gene synonyms, ordered locus names, ORF names and EC numbers (as `EC 1.2.3.4`, including those of an entry's domains and chains) are synonyms. TrEMBL entries have no names.
* **Wikidata:** the tab-separated results of the three SPARQL queries; output files are named `Wikidata_<subset>_*`.

### Validate and convert the SSSOM files

```shell
# Validate against the SSSOM schema with sssom-py (the database workflows run this too)
bash scripts/validate_sssom.sh datasources/*/recentData/*.sssom.tsv

# Check the IDs against the source's ID pattern in the BridgeDb data source registry
# (datasources.tsv); the NCBI, UniProt and Wikidata workflows run this too
bash scripts/check_id_patterns.sh "Entrez Gene" datasources/ncbi/recentData/NCBI_secID2priID.tsv
bash scripts/check_id_patterns.sh UniProtKB datasources/uniprot/recentData/UniProt_secID2priID.tsv
bash scripts/check_id_patterns.sh Wikidata datasources/wikidata/recentData/Wikidata_*_secID2priID.tsv

# Convert to SSSOM RDF (Turtle, .ttl), OWL (RDF/XML, .owl) and SSSOM JSON (.json)
bash scripts/convert_sssom.sh converted datasources/*/recentData/*.sssom.tsv
```

Both scripts need [uv](https://docs.astral.sh/uv/), which runs a pinned version of sssom-py without installing it (set `SSSOM_PY_VERSION` to use another). `convert_sssom.sh` checks that every output file parses. In GitHub Actions, the **Convert SSSOM to RDF, OWL and JSON** workflow (`sssom2rdf.yml`) runs after each successful scheduled or manual database build on the default branch: it downloads that build's artifact, validates and converts its SSSOM files, and uploads the gzipped results (`.ttl.gz`, `.owl.gz`, `.json.gz` and the `.sssom.tsv.gz`) as `<source>_sssom_converted`. sssom-py holds a whole mapping set in memory, so every SSSOM file is checked for its size: one with more than 100,000 mappings (now NCBI, about 167,000, and UniProt, about 1.2 million) is validated and converted in parts of 100,000 mappings (`<name>_part01.sssom.ttl`, `_part02`, …; split by `scripts/split_sssom.sh`, set `SSSOM_PART_SIZE` to change the size). This also applies to the validation in the database workflows, and to any mapping set that grows past the limit later. Every part has the full metadata header with the same `mapping_set_id`, so together the parts form the one mapping set; the `.sssom.tsv.gz` is the complete set. A mapping set is converted only when it changed since the last conversion: a checksum of the SSSOM files (without `publication_date`) and of the conversion scripts is stored as `<source>_sssom_checksum` and compared on the next run. Started manually, it converts the latest successful build of every source, or of one source; tick *force* to convert an unchanged mapping set again.

---

## 📦 Releases

The mapping files are released and archived on [Zenodo](https://zenodo.org).

Each database workflow reports how many mappings were added and removed compared with a baseline, fetched by `scripts/fetch_baseline.sh`: by default the mappings of the latest successful earlier run of that workflow (its build artifact). Once a release is published, set its Zenodo record ID as `zenodo_record=` in `datasources/zenodo.config` (one record for all sources) to compare new builds with that release instead; a source whose files are not in the record keeps comparing with its previous build.

`scripts/mapping_stats.sh` calculates the descriptive statistics of the mapping files (primary and secondary IDs and labels, and the number of mappings), as a plain table and as LaTeX table cells. Each database workflow runs it on its own output, shows the result in the run summary and adds it to the build artifact as `mapping_stats.txt`; run locally, `bash scripts/mapping_stats.sh` covers every source in `datasources/*/recentData/` (or give one source, e.g. `bash scripts/mapping_stats.sh chebi`).

After a successful build (not for pull requests), every database workflow creates or updates one GitHub issue per source, *<SOURCE> Dataset Update Report*, with the report of `scripts/update_report.sh`: the release, the ID mappings added and removed per mapping set since the baseline, and the mapping statistics. When mappings changed, the report is also added as a comment, so the issue keeps the history of changes. A failed run creates or updates the issue *<SOURCE> mapping workflow failed*.
