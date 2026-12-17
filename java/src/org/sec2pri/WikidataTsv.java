package org.sec2pri;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Converts the result of one Wikidata SPARQL query (datasources/wikidata/queries/*.rq, as
 * tab-separated values from the QLever endpoint) into the standard mapping files.
 *
 * Expected columns, by position (the header names differ per query):
 *   1. primary item IRI, 2. redirected (secondary) item IRI or empty,
 *   3. English label of the primary item, 4. one English alias of the primary item.
 * A redirect (owl:sameAs) from a secondary to a primary item becomes a secondary-to-primary pair;
 * labels and aliases fill the name-to-synonym file.
 */
public final class WikidataTsv {

    private static final String ENTITY_IRI = "http://www.wikidata.org/entity/";

    private WikidataTsv() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 7) {
            System.err.println("Usage: java org.sec2pri.WikidataTsv <queryResult.tsv> <subset> <outputDir> <version> <date> <provider> <systemCode>");
            System.err.println("  <subset> names the mapping set, e.g. metabolites, gene or protein; output files are Wikidata_<subset>_*.");
            System.exit(1);
        }

        File inputFile = new File(args[0]);
        String subset = args[1];
        File outputDir = new File(args[2]);
        SourceConfig config = new SourceConfig("Wikidata", args[3], args[4], args[5], args[6], "wikidata")
            .withOutputName("Wikidata_" + subset);

        MappingData data = new MappingData();
        parse(inputFile, data);
        OutputWriter.writeAll(data, config, outputDir);
    }

    static void parse(File inputFile, MappingData data) throws IOException {
        // One query row per alias, so each redirect appears on several rows: keep each pair once.
        Set<String> seenPairs = new HashSet<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(inputFile), StandardCharsets.UTF_8))) {
            String header = reader.readLine();
            if (header == null || !header.startsWith("?")) {
                throw new IOException("Not a SPARQL TSV result (missing ?variable header): " + inputFile);
            }
            String line;
            while ((line = reader.readLine()) != null) {
                String[] columns = line.split("\t", -1);
                String primaryId = itemId(column(columns, 0));
                if (primaryId.isEmpty()) {
                    continue;
                }
                MappingData.Entity entity = data.entity(primaryId);
                String name = literal(column(columns, 2));
                if (entity.primaryLabel.isEmpty()) {
                    entity.setLabel(name);
                }
                String synonym = literal(column(columns, 3));
                if (!synonym.equals(entity.primaryLabel)) {
                    entity.addSynonym(synonym);
                }

                String secondaryId = itemId(column(columns, 1));
                if (!secondaryId.isEmpty() && !secondaryId.equals(primaryId)
                        && seenPairs.add(primaryId + "\t" + secondaryId)) {
                    // A redirected item has no label of its own.
                    data.addPair(primaryId, secondaryId);
                }
            }
        }
    }

    private static String column(String[] columns, int index) {
        return index < columns.length ? columns[index].trim() : "";
    }

    /** "&lt;http://www.wikidata.org/entity/Q42&gt;" becomes "Q42"; anything that is not an item gives "". */
    static String itemId(String value) {
        if (value.startsWith("<") && value.endsWith(">")) {
            value = value.substring(1, value.length() - 1);
        }
        if (value.startsWith(ENTITY_IRI)) {
            value = value.substring(ENTITY_IRI.length());
        }
        return value.matches("Q[0-9]+") ? value : "";
    }

    /** A SPARQL TSV literal such as "caffeine"@en becomes caffeine, with escapes undone. */
    static String literal(String value) {
        int end = value.lastIndexOf('"');
        if (!value.startsWith("\"") || end <= 0) {
            return value;
        }
        String text = value.substring(1, end);
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && i + 1 < text.length()) {
                char next = text.charAt(++i);
                switch (next) {
                    case 't': out.append('\t'); break;
                    case 'n': out.append('\n'); break;
                    case 'r': out.append('\r'); break;
                    default: out.append(next); break;
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }
}
