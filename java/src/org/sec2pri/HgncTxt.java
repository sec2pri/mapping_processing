package org.sec2pri;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HgncTxt {

    private HgncTxt() {
        // Utility class
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 7) {
            throw new IllegalArgumentException(
                "Usage: HgncTxt <withdrawn.tsv> <complete.tsv> <outputDir> <version> <date> <provider> <systemCode>"
            );
        }

        String withdrawnFile = args[0];
        String completeFile  = args[1];
        File outputDir       = new File(args[2]);
        String version       = args[3];
        String date          = args[4];
        String provider      = args[5];
        String systemCode    = args[6];

        MappingData mappingData = new MappingData();

        // 1. Process active complete dataset
        parseComplete(completeFile, mappingData);

        // 2. Process secondary/withdrawn dataset
        parseWithdrawn(withdrawnFile, mappingData);

        // 3. Construct config and write output files
        SourceConfig config = new SourceConfig("HGNC", systemCode, version, "HGNC", date, provider);
        OutputWriter.writeAll(mappingData, config, outputDir);
    }

    private static void parseComplete(String filePath, MappingData mappingData) throws IOException {
        try (BufferedReader reader = createReader(filePath)) {
            String headerLine = reader.readLine();
            if (headerLine == null) return;

            Map<String, Integer> colIndex = buildHeaderMap(headerLine);
            String line;

            while ((line = reader.readLine()) != null) {
                String[] columns = line.split("\t", -1);
                String id = getValue(columns, colIndex, "hgnc_id");
                if (id.isEmpty()) continue;

                MappingData.Entity entity = mappingData.entity(id);
                entity.setLabel(getValue(columns, colIndex, "symbol"));

                addSynonyms(entity, getValue(columns, colIndex, "alias_symbol"));
                addSynonyms(entity, getValue(columns, colIndex, "prev_symbol"));
            }
        }
    }

    private static void parseWithdrawn(String filePath, MappingData mappingData) throws IOException {
        try (BufferedReader reader = createReader(filePath)) {
            String headerLine = reader.readLine();
            if (headerLine == null) return;

            Map<String, Integer> colIndex = buildHeaderMap(headerLine);
            String mergedHeader = findMatchingHeader(colIndex, "MERGED_INTO_REPORT");
            String line;

            while ((line = reader.readLine()) != null) {
                String[] columns = line.split("\t", -1);
                String secondaryId    = getValue(columns, colIndex, "HGNC_ID");
                String secondaryLabel = getValue(columns, colIndex, "WITHDRAWN_SYMBOL");

                if (secondaryId.isEmpty()) continue;

                String status = (mergedHeader != null) ? getValue(columns, colIndex, mergedHeader) : "";
                if (status.isEmpty()) {
                    status = getValue(columns, colIndex, "STATUS");
                }

                String statusTrimmed = status.trim();
                if (statusTrimmed.isEmpty() || statusTrimmed.toUpperCase().contains("ENTRY WITHDRAWN")) {
                    mappingData.addPair(MappingData.WITHDRAWN, "", secondaryId, secondaryLabel);
                    continue;
                }

                // Parse entries merged into other primary IDs
                String[] mergedEntries = status.split(",\\s*");
                for (String entry : mergedEntries) {
                    String[] parts = entry.split("\\|", -1);
                    String primaryId    = parts[0].trim();
                    String primaryLabel = parts.length > 1 ? parts[1].trim() : "";

                    if (!isValidHgncId(primaryId)) {
                        mappingData.addPair(MappingData.WITHDRAWN, "", secondaryId, secondaryLabel);
                    } else {
                        MappingData.Entity entity = mappingData.entity(primaryId);
                        if (!primaryLabel.isEmpty()) {
                            entity.setLabel(primaryLabel);
                        }
                        entity.addSynonym(secondaryLabel);
                        mappingData.addPair(primaryId, entity.primaryLabel, secondaryId, secondaryLabel);
                    }
                }
            }
        }
    }

    private static boolean isValidHgncId(String id) {
        if (id == null || id.isEmpty()) return false;
        String clean = id.toUpperCase().startsWith("HGNC:") ? id.substring(5).trim() : id.trim();
        return clean.matches("\\d+");
    }

    private static void addSynonyms(MappingData.Entity entity, String synonymString) {
        if (!synonymString.isEmpty()) {
            for (String synonym : synonymString.split("\\|")) {
                entity.addSynonym(synonym.trim());
            }
        }
    }

    private static BufferedReader createReader(String filePath) throws IOException {
        return new BufferedReader(new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8));
    }

    private static Map<String, Integer> buildHeaderMap(String header) {
        Map<String, Integer> map = new LinkedHashMap<>();
        String[] columns = header.split("\t", -1);
        for (int j = 0; j < columns.length; j++) {
            map.put(columns[j].trim(), j);
        }
        return map;
    }

    private static String getValue(String[] columns, Map<String, Integer> colIndex, String key) {
        Integer index = colIndex.get(key);
        return (index == null || index >= columns.length) ? "" : columns[index].trim();
    }

    private static String findMatchingHeader(Map<String, Integer> colIndex, String substring) {
        for (String key : colIndex.keySet()) {
            if (key.contains(substring)) {
                return key;
            }
        }
        return null;
    }
}
