package org.sec2pri;

public class SourceConfig {
    private final String sourceName;
    private final String releaseVersion;
    private final String releaseDate;
    private final String provider;
    private final String systemCode;
    private String curiePrefix = "";
    // License of the source data, which the mapping set inherits. Set per source with
    // -Dsec2pri.license=<URL> (from the "license" value in datasources/<source>/config).
    // Empty when unknown: the SSSOM license field is then left out rather than guessed.
    private final String license = System.getProperty("sec2pri.license", "").trim();
    // Extra detail on the upstream release for the SSSOM mapping_set_description, set with
    // -Dsec2pri.releaseNote=<text>; e.g. the Wikidata dump that the QLever index was built from.
    // Empty when there is nothing to add.
    private final String releaseNote = System.getProperty("sec2pri.releaseNote", "").trim();
    // Base name of the output files; defaults to the source name. Lets one source write several
    // mapping sets, e.g. Wikidata_gene_secID2priID.tsv and Wikidata_protein_secID2priID.tsv.
    private String outputName;
    private String nameColumnHeader;
    private String synonymColumnHeader;

    public SourceConfig(String sourceName, String releaseVersion, String releaseDate, String provider, String systemCode) {
        this(sourceName, releaseVersion, releaseDate, provider, systemCode, "");
    }

    public SourceConfig(String sourceName, String releaseVersion, String releaseDate, String provider, String systemCode, String curiePrefix) {
        this.sourceName = sourceName;
        this.releaseVersion = releaseVersion;
        this.releaseDate = releaseDate;
        this.provider = provider;
        this.systemCode = systemCode;
        this.curiePrefix = curiePrefix != null ? curiePrefix : "";

        if ("HGNC".equalsIgnoreCase(sourceName) || "NCBI".equalsIgnoreCase(sourceName)) {
            this.nameColumnHeader = "symbol";
            this.synonymColumnHeader = "alias";
        } else {
            this.nameColumnHeader = "name";
            this.synonymColumnHeader = "synonym";
        }
    }

    public String getSourceName() { return sourceName; }
    public String getReleaseVersion() { return releaseVersion; }
    public String getReleaseDate() { return releaseDate; }
    public String getProvider() { return provider; }
    public String getSystemCode() { return systemCode; }
    public String getCuriePrefix() { return curiePrefix; }
    public String getLicense() { return license; }
    public String getReleaseNote() { return releaseNote; }
    public String getOutputName() { return outputName != null ? outputName : sourceName; }

    public SourceConfig withOutputName(String outputName) {
        this.outputName = outputName;
        return this;
    }

    public String getNameColumnHeader() { return nameColumnHeader; }
    public String getSynonymColumnHeader() { return synonymColumnHeader; }

    public String getName2SynonymFileName() {
        return getOutputName() + "_" + nameColumnHeader + "2" + synonymColumnHeader + ".tsv";
    }
}
