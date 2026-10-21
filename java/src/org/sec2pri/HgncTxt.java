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

                // Ensure primary ID format "HGNC:1234"
                String formattedId = formatHgncId(id);
                if (formattedId == null) continue;

                MappingData.Entity entity = mappingData.entity(formattedId);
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
            
            // Locate MERGED_INTO_REPORT column or fall back to STATUS
            String mergedHeader = findMatchingHeader(colIndex, "MERGED_INTO_REPORT");

            String line;
            while ((line = reader.readLine()) != null) {
                String[] columns = line.split("\t", -1);
                String rawSecondaryId = getValue(columns, colIndex, "HGNC_ID");
                String secondaryLabel = getValue(columns, colIndex, "WITHDRAWN_SYMBOL");

                if (rawSecondaryId.isEmpty()) continue;
                String secondaryId = formatHgncId(rawSecondaryId);
                if (secondaryId == null) continue;

                // Extract merged report or status column
                String status = (mergedHeader != null) ? getValue(columns, colIndex, mergedHeader) : "";
                if (status.isEmpty()) {
                    status = getValue(columns, colIndex, "STATUS");
                }

                String statusTrimmed = status.trim();

                // Check for pure "Entry Withdrawn" without merged targets
                if (statusTrimmed.isEmpty() || statusTrimmed.equalsIgnoreCase("Entry Withdrawn") 
                        || statusTrimmed.equalsIgnoreCase("HGNC:Entry Withdrawn")) {
                    mappingData.addPair(MappingData.WITHDRAWN, "", secondaryId, secondaryLabel);
                    continue;
                }

                // Split entries merged into one or more targets (e.g. "HGNC:17081|B3GNT6|Approved")
                String[] mergedEntries = status.split(",\\s*");
                boolean hasValidPrimary = false;

                for (String entry : mergedEntries) {
                    if (entry.trim().isEmpty()) continue;

                    String[] parts = entry.split("\\|", -1);
                    String rawPrimaryId = parts[0].trim();
                    String primaryLabel = parts.length > 1 ? parts[1].trim() : "";

                    String formattedPrimaryId = formatHgncId(rawPrimaryId);

                    if (formattedPrimaryId != null) {
                        hasValidPrimary = true;
                        MappingData.Entity entity = mappingData.entity(formattedPrimaryId);
                        if (!primaryLabel.isEmpty() && (entity.primaryLabel == null || entity.primaryLabel.isEmpty())) {
                            entity.setLabel(primaryLabel);
                        }
                        if (!secondaryLabel.isEmpty()) {
                            entity.addSynonym(secondaryLabel);
                        }
                        mappingData.addPair(formattedPrimaryId, entity.primaryLabel, secondaryId, secondaryLabel);
                    }
                }

                // If no entry yielded a valid numeric primary HGNC ID
                if (!hasValidPrimary) {
                    mappingData.addPair(MappingData.WITHDRAWN, "", secondaryId, secondaryLabel);
                }
            }
        }
    }

    /**
     * Validates and formats HGNC IDs.
     * Accepts "1234" or "HGNC:1234" and returns "HGNC:1234".
     * Returns null for non-numeric entries (e.g. "Entry Withdrawn", "HGNC:Entry Withdrawn").
     */
    private static String formatHgncId(String rawId) {
        if (rawId == null) return null;
        String trimmed = rawId.trim();
        if (trimmed.isEmpty()) return null;

        String digits;
        if (trimmed.toUpperCase().startsWith("HGNC:")) {
            digits = trimmed.substring(5).trim();
        } else {
            digits = trimmed;
        }

        if (digits.matches("\\d+")) {
            return "HGNC:" + digits;
        }
        return null;
    }

    private static void addSynonyms(MappingData.Entity entity, String synonymString) {
        if (synonymString != null && !synonymString.trim().isEmpty()) {
            for (String synonym : synonymString.split("\\|")) {
                String clean = synonym.trim();
                if (!clean.isEmpty()) {
                    entity.addSynonym(clean);
                }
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
            if (key.toUpperCase().contains(substring.toUpperCase())) {
                return key;
            }
        }
        return null;
    }
}
