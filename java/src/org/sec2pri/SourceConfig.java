package org.sec2pri;

public class SourceConfig {
    private final String sourceName;
    private final String releaseVersion;
    private final String releaseDate;
    private final String provider;
    private final String systemCode;
    private String nameColumnHeader;
    private String synonymColumnHeader;

    public SourceConfig(String sourceName, String releaseVersion, String releaseDate, String provider, String systemCode) {
        this.sourceName = sourceName;
        this.releaseVersion = releaseVersion;
        this.releaseDate = releaseDate;
        this.provider = provider;
        this.systemCode = systemCode;

        // Domain-specific column headers: 'symbol' & 'alias' for genes, 'name' & 'synonym' for others
        if ("HGNC".equalsIgnoreCase(sourceName)) {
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

    public String getNameColumnHeader() { return nameColumnHeader; }
    public void setNameColumnHeader(String nameColumnHeader) { this.nameColumnHeader = nameColumnHeader; }

    public String getSynonymColumnHeader() { return synonymColumnHeader; }
    public void setSynonymColumnHeader(String synonymColumnHeader) { this.synonymColumnHeader = synonymColumnHeader; }
}
