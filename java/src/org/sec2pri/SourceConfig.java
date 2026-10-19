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

        // Auto-update rel<number> in provider URL using current version argument
        if (mappingProvider != null && version != null && !version.isEmpty()) {
            this.mappingProvider = mappingProvider.replaceAll("rel\\d+", "rel" + version);
        } else {
            this.mappingProvider = mappingProvider;
        }

        // Dynamically set mapping_set_id using release version (e.g. omicsfixid_chebi_rel255)
        String relTag = (version != null && !version.isEmpty())
                ? (version.startsWith("rel") ? version : "rel" + version)
                : "01";
        this.mappingSetId = "omicsfixid_" + sourceName.toLowerCase() + "_" + relTag;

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
