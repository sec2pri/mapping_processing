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

    public static void parseCompleteSet(File completeSetFile, MappingData mappingData) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(completeSetFile), StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                return;
            }

            // 1. Map header column names to 0-based index positions
            String[] headers = headerLine.split("\t", -1);
            Map<String, Integer> colMap = new HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                colMap.put(headers[i].trim().toLowerCase(), i);
            }

            int colHgncId      = colMap.getOrDefault("hgnc_id", -1);
            int colSymbol      = colMap.getOrDefault("symbol", -1);
            int colAliasSymbol = colMap.getOrDefault("alias_symbol", -1);
            int colPrevSymbol  = colMap.getOrDefault("prev_symbol", -1);

            if (colHgncId == -1 || colSymbol == -1) {
                throw new IllegalArgumentException("hgnc_complete_set.txt missing required headers: hgnc_id, symbol");
            }

            // 2. Process records line-by-line
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] columns = line.split("\t", -1);
                if (colHgncId >= columns.length || colSymbol >= columns.length) {
                    continue;
                }

                String hgncId = columns[colHgncId].trim();
                String symbol = columns[colSymbol].trim();

                if (hgncId.isEmpty()) {
                    continue;
                }

                // =========================================================
                // INGEST ENTITY SYMBOL & ALIASES (TARGET SNIPPET LOCATION)
                // =========================================================
                MappingData.Entity entity = mappingData.entity(hgncId);
                entity.setLabel(symbol);

                // 1. Ingest Alias Symbols (pipe-separated)
                if (colAliasSymbol >= 0 && colAliasSymbol < columns.length && !columns[colAliasSymbol].trim().isEmpty()) {
                    for (String alias : columns[colAliasSymbol].split("\\|")) {
                        String cleanAlias = alias.trim();
                        if (!cleanAlias.isEmpty()) {
                            entity.addSynonym(cleanAlias);
                        }
                    }
                }

                // 2. Ingest Previous Symbols (pipe-separated)
                if (colPrevSymbol >= 0 && colPrevSymbol < columns.length && !columns[colPrevSymbol].trim().isEmpty()) {
                    for (String prev : columns[colPrevSymbol].split("\\|")) {
                        String cleanPrev = prev.trim();
                        if (!cleanPrev.isEmpty()) {
                            entity.addSynonym(cleanPrev);
                        }
                    }
                }
                // =========================================================
            }
        }
    }
}
