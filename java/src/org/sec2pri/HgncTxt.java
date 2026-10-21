package org.sec2pri;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HgncTxt {

    public static void main(String[] args) {
        if (args.length < 7) {
            System.err.println("Usage: java org.sec2pri.HgncTxt <withdrawnFile> <completeSetFile> <outputDir> <version> <date> <provider> <systemCode>");
            System.exit(1);
        }

        File withdrawnFile   = new File(args[0]);
        File completeSetFile = new File(args[1]);
        File outputDir       = new File(args[2]);
        String version       = args[3];
        String date          = args[4];
        String provider      = args[5];
        String systemCode    = args[6];

        try {
            MappingData mappingData = new MappingData();
            SourceConfig config = new SourceConfig("HGNC", version, date, provider, systemCode);

            if (completeSetFile.exists()) {
                parseCompleteSet(completeSetFile, mappingData);
            }

            if (withdrawnFile.exists()) {
                parseWithdrawn(withdrawnFile, mappingData);
            }

            OutputWriter.writeAll(mappingData, config, outputDir);
            System.out.println("HGNC preprocessing completed successfully.");
        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static String formatHgncId(String id) {
        if (id == null) return "";
        String clean = id.replaceAll("^\uFEFF", "").trim();
        if (clean.isEmpty()) return "";
        if (clean.toUpperCase().startsWith("HGNC:")) {
            return clean.toUpperCase();
        }
        if (clean.matches("^[0-9]+$")) {
            return "HGNC:" + clean;
        }
        return clean;
    }

    public static void parseWithdrawn(File withdrawnFile, MappingData mappingData) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(withdrawnFile), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) return;

            String[] headers = headerLine.replaceAll("^\uFEFF", "").split("\t", -1);
            Map<String, Integer> colMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                colMap.put(headers[i].trim().toLowerCase(), i);
            }

            int colHgncId     = colMap.getOrDefault("hgnc_id", -1);
            int colSymbol     = colMap.getOrDefault("symbol", -1);
            int colMergedInto = colMap.containsKey("merged_into_withdrawn") 
                                ? colMap.get("merged_into_withdrawn") 
                                : colMap.getOrDefault("merged_into", -1);

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] columns = line.split("\t", -1);
                if (colHgncId >= 0 && colHgncId < columns.length) {
                    String hgncId = formatHgncId(columns[colHgncId]);
                    String symbol = (colSymbol >= 0 && colSymbol < columns.length) ? columns[colSymbol].trim() : "";
                    String mergedInto = (colMergedInto >= 0 && colMergedInto < columns.length) ? columns[colMergedInto].trim() : "";

                    if (!hgncId.isEmpty()) {
                        if (!mergedInto.isEmpty()) {
                            for (String priIdRaw : mergedInto.split("[|,]")) {
                                String cleanPri = formatHgncId(priIdRaw);
                                if (!cleanPri.isEmpty()) {
                                    mappingData.addPair(cleanPri, "", hgncId, symbol);
                                }
                            }
                        } else {
                            mappingData.addWithdrawn(hgncId, symbol);
                        }
                    }
                }
            }
        }
    }

    public static void parseCompleteSet(File completeSetFile, MappingData mappingData) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(completeSetFile), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) return;

            String[] headers = headerLine.replaceAll("^\uFEFF", "").split("\t", -1);
            Map<String, Integer> colMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                colMap.put(headers[i].trim().toLowerCase(), i);
            }

            int colHgncId      = colMap.getOrDefault("hgnc_id", -1);
            int colSymbol      = colMap.getOrDefault("symbol", -1);
            int colAliasSymbol = colMap.getOrDefault("alias_symbol", -1);
            int colPrevSymbol  = colMap.getOrDefault("prev_symbol", -1);
            int colPrevId      = colMap.getOrDefault("prev_id", -1);

            if (colHgncId == -1 || colSymbol == -1) {
                throw new IllegalArgumentException("hgnc_complete_set.txt missing required headers: hgnc_id, symbol");
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;

                String[] columns = line.split("\t", -1);
                if (colHgncId >= columns.length || colSymbol >= columns.length) continue;

                String hgncId = formatHgncId(columns[colHgncId]);
                String symbol = columns[colSymbol].trim();

                if (hgncId.isEmpty()) continue;

                MappingData.Entity entity = mappingData.entity(hgncId);
                entity.setLabel(symbol);

                // 1. Ingest Alias Symbols
                if (colAliasSymbol >= 0 && colAliasSymbol < columns.length && !columns[colAliasSymbol].trim().isEmpty()) {
                    for (String alias : columns[colAliasSymbol].split("\\|")) {
                        String cleanAlias = alias.trim();
                        if (!cleanAlias.isEmpty()) {
                            entity.addSynonym(cleanAlias);
                        }
                    }
                }

                // 2. Ingest Previous Symbols
                if (colPrevSymbol >= 0 && colPrevSymbol < columns.length && !columns[colPrevSymbol].trim().isEmpty()) {
                    for (String prev : columns[colPrevSymbol].split("\\|")) {
                        String cleanPrev = prev.trim();
                        if (!cleanPrev.isEmpty()) {
                            entity.addSynonym(cleanPrev);
                        }
                    }
                }

                // 3. Ingest Secondary HGNC IDs (prev_id mapping to primary hgnc_id)
                if (colPrevId >= 0 && colPrevId < columns.length && !columns[colPrevId].trim().isEmpty()) {
                    for (String prevIdRaw : columns[colPrevId].split("\\|")) {
                        String cleanPrevId = formatHgncId(prevIdRaw);
                        if (!cleanPrevId.isEmpty()) {
                            mappingData.addPair(hgncId, symbol, cleanPrevId, "");
                        }
                    }
                }
            }
        }
    }
}
