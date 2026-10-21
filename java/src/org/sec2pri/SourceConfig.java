package org.sec2pri;

public class SourceConfig {
    public final String sourceName;
    public final String systemCode;
    public final String releaseVersion;
    public final String sourceDb;
    public final String releaseDate;
    public final String provider;

    public SourceConfig(String sourceName, String systemCode, String releaseVersion, String sourceDb, String releaseDate, String provider) {
        this.sourceName = sourceName;
        this.systemCode = systemCode;
        this.releaseVersion = releaseVersion;
        this.sourceDb = sourceDb;
        this.releaseDate = releaseDate;
        this.provider = provider;
    }

    public String getSourceName() { return sourceName; }
    public String getSystemCode() { return systemCode; }
    public String getReleaseVersion() { return releaseVersion; }
    public String getSourceDb() { return sourceDb; }
    public String getReleaseDate() { return releaseDate; }
    public String getProvider() { return provider; }
}
