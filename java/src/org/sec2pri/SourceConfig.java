package org.sec2pri;

import java.util.LinkedHashMap;
import java.util.Map;

final class SourceConfig {
    final String sourceName;
    final String systemCode;
    final String version;
    final String idPrefix;
    final String mappingDate;
    final String mappingProvider;
    final String mappingSetId;
    final String mappingSetDescription;
    final String comment;
    final String license;
    final Map<String, String> curieMap = new LinkedHashMap<>();

    SourceConfig(String sourceName, String systemCode, String version, String idPrefix,
                String mappingDate, String mappingProvider) {
        this.sourceName = sourceName;
        this.systemCode = systemCode;
        this.version = version;
        this.idPrefix = idPrefix;
        this.mappingDate = mappingDate;

        // Clean and format version tag (e.g. "255" -> "rel255", "rel255" -> "rel255")
        String relTag = (version != null && !version.trim().isEmpty())
                ? (version.startsWith("rel") ? version.trim() : "rel" + version.trim())
                : "rel";

        // Dynamically assign mapping_set_id using release tag (e.g. omicsfixid_chebi_rel255)
        this.mappingSetId = "omicsfixid_" + sourceName.toLowerCase() + "_" + relTag;

        // Dynamically assign mapping_provider URL
        if (mappingProvider != null && !mappingProvider.trim().isEmpty()) {
            this.mappingProvider = mappingProvider.replaceAll("rel\\d+", relTag);
        } else {
            this.mappingProvider = "https://ftp.ebi.ac.uk/pub/databases/chebi/archive/" + relTag + "/SDF/";
        }

        this.mappingSetDescription = "Secondary to primary ID mappings for " + sourceName + ", generated for the omicsFixID project.";
        this.comment = "Secondary identifiers are mapped to current primary identifiers.";
        this.license = "https://creativecommons.org/publicdomain/zero/1.0/";
        curieMap.put(idPrefix, iriFor(idPrefix));
        curieMap.put("IAO", "http://purl.obolibrary.org/obo/IAO_");
        curieMap.put("oboInOwl", "http://www.geneontology.org/formats/oboInOwl#");
    }

    String curie(String id) {
        if (id == null || id.isEmpty() || id.contains(":")) return id == null ? "" : id;
        return idPrefix + ":" + id;
    }

    private static String iriFor(String prefix) {
        if ("CHEBI".equals(prefix)) return "http://purl.obolibrary.org/obo/CHEBI_";
        if ("HMDB".equals(prefix)) return "http://www.hmdb.ca/metabolites/";
        if ("HGNC".equals(prefix)) return "http://identifiers.org/hgnc/";
        if ("NCBI".equals(prefix)) return "http://www.ncbi.nlm.nih.gov/gene/";
        if ("UniProt".equals(prefix)) return "http://identifiers.org/uniprot/";
        return "";
    }
}
