package org.sec2pri;

import java.io.*;
import java.util.*;
import java.util.regex.*;

/**
 * ChEBI secondary-to-primary mappings, from the ChEBI flat files.
 *
 * <p>compounds.tsv lists every current entry (with or without a structure) with its name and star
 * rating; these are the primary IDs. names.tsv gives their synonyms, IUPAC names, INNs, UniProt
 * names and brand names. All names use the plain ASCII form (e.g. "(+)-Delta(3)-carene" rather
 * than HTML markup); non-English and deprecated names are left out. secondary_ids.tsv gives the
 * secondary-to-primary pairs; each pair gets a comment with the star rating of its primary ID.
 */
public final class ChebiTsv {
    // Each mapping gets a comment with the star rating of its primary ID, so users can filter,
    // e.g. on 3-star only.
    static final String THREE_STAR_COMMENT = "Primary ID is a ChEBI 3-star entry (manually annotated by the ChEBI team).";
    static final String TWO_STAR_COMMENT = "Primary ID is a ChEBI 2-star entry (manually annotated by third parties).";
    static final String ONE_STAR_COMMENT = "Primary ID is a ChEBI 1-star entry (preliminary, not yet curated).";
    static final String NO_STAR_COMMENT = "Primary ID is not in the ChEBI compounds.tsv of this release, so it has no star rating.";

    /** names.tsv status of deprecated names (status.tsv: 1 CHECKED, 3 OK, 7 DEPRECATED, 9 SUBMITTED). */
    private static final String DEPRECATED_STATUS = "7";

    private ChebiTsv() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 7) {
            throw new IllegalArgumentException(
                "Usage: ChebiTsv <secondary_ids.tsv> <compounds.tsv> <names.tsv> <outputDir> <version> <date> <provider>"
            );
        }

        File secIdsFile = new File(args[0]);
        File compoundsFile = new File(args[1]);
        File namesFile = new File(args[2]);
        File outputDir = new File(args[3]);
        String version = args[4];
        String date = args[5];
        String provider = args[6];

        MappingData data = new MappingData();
        Map<String, String> stars = new HashMap<>();
        parseCompounds(compoundsFile, data, stars);
        parseSecondaryIds(secIdsFile, data);
        parseNames(namesFile, data);
        addStarComments(data, stars);

        OutputWriter.writeAll(
            data,
            new SourceConfig("ChEBI", version, date, provider, "Ce", "CHEBI"),
            outputDir
        );
    }

    static void parseSecondaryIds(File file, MappingData data) throws IOException {
        if (file == null || !file.exists()) {
            System.err.println("[WARN] Secondary IDs file not found: " + file);
            return;
        }

        try (BufferedReader in = new BufferedReader(new FileReader(file))) {
            String line;
            int priCol = -1;
            int secCol = -1;

            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;

                String[] parts = line.split("\t");

                if (priCol == -1 && secCol == -1) {
                    for (int i = 0; i < parts.length; i++) {
                        String col = parts[i].trim().toUpperCase(Locale.ROOT);
                        if (col.equals("COMPOUND_ID") || col.equals("PRIMARY_ID") || col.equals("CHEBI_ID") || col.equals("PRI_ID")) {
                            priCol = i;
                        } else if (col.contains("SECONDARY") || col.equals("SEC_ID")) {
                            secCol = i;
                        }
                    }
                    if (priCol != -1 && secCol != -1) {
                        continue;
                    } else {
                        priCol = parts.length > 2 ? 1 : 0;
                        secCol = parts.length > 2 ? 2 : 1;
                    }
                }

                if (parts.length <= Math.max(priCol, secCol)) continue;

                String priId = formatId(parts[priCol]);
                String secId = formatId(parts[secCol]);

                if (!priId.isEmpty() && !secId.isEmpty()) {
                    MappingData.Entity e = data.entity(priId);
                    String label = (e != null) ? e.primaryLabel : "";
                    data.addPair(priId, label, secId, "");
                }
            }
        }
    }

    /**
     * compounds.tsv: every current entry (status CHECKED, OK or SUBMITTED), including entries without
     * a structure. Each becomes a primary ID with its ASCII name as label;
     * with its star rating.
     */
    static void parseCompounds(File file, MappingData data, Map<String, String> stars) throws IOException {
        try (BufferedReader in = utf8(file)) {
            List<String> columns = header(in, file, "chebi_accession", "ascii_name", "stars");
            int idCol = columns.indexOf("chebi_accession");
            int nameCol = columns.indexOf("ascii_name");
            int starCol = columns.indexOf("stars");
            String[] parts;
            while ((parts = nextRecord(in, columns.size())) != null) {
                String id = formatId(parts[idCol]);
                if (id.isEmpty()) continue;
                data.entity(id).setLabel(unquote(parts[nameCol]));
                String star = parts[starCol].trim();
                if (!star.isEmpty()) stars.put(id, star);
            }
        }
    }

    /**
     * names.tsv: one name per row (SYNONYM, IUPAC NAME, INN, UNIPROT NAME, BRAND NAME) for an entry
     * in compounds.tsv. English, non-deprecated names become synonyms, in their ASCII form.
     */
    static void parseNames(File file, MappingData data) throws IOException {
        try (BufferedReader in = utf8(file)) {
            List<String> columns = header(in, file, "compound_id", "ascii_name", "status_id", "language_code");
            int idCol = columns.indexOf("compound_id");
            int nameCol = columns.indexOf("ascii_name");
            int statusCol = columns.indexOf("status_id");
            int languageCol = columns.indexOf("language_code");
            String[] parts;
            while ((parts = nextRecord(in, columns.size())) != null) {
                if (DEPRECATED_STATUS.equals(parts[statusCol].trim())) continue;
                if (!"en".equals(parts[languageCol].trim())) continue;
                MappingData.Entity e = data.getEntities().get(formatId(parts[idCol]));
                if (e == null) continue;  // not a current entry
                String name = unquote(parts[nameCol]);
                if (!name.equals(e.primaryLabel)) e.addSynonym(name);
            }
        }
    }

    private static BufferedReader utf8(File file) throws IOException {
        return new BufferedReader(new InputStreamReader(new FileInputStream(file), java.nio.charset.StandardCharsets.UTF_8));
    }

    private static List<String> header(BufferedReader in, File file, String... required) throws IOException {
        String line = in.readLine();
        if (line == null) throw new IOException("Empty file: " + file);
        List<String> columns = Arrays.asList(line.split("\t", -1));
        for (String column : required) {
            if (!columns.contains(column)) throw new IOException("No " + column + " column in " + file + ": " + line);
        }
        return columns;
    }

    /** Next tab-separated record; a few quoted fields contain line breaks, so lines are joined until complete. */
    private static String[] nextRecord(BufferedReader in, int columnCount) throws IOException {
        String line;
        while ((line = in.readLine()) != null) {
            String record = line;
            while (record.split("\t", -1).length < columnCount && (line = in.readLine()) != null) {
                record += "\n" + line;
            }
            String[] parts = record.split("\t", -1);
            if (parts.length >= columnCount) return parts;
        }
        return null;
    }

    /** Formatting tags that ChEBI leaves in some ascii_name values, e.g. "2'-<em>O</em>-methyluridine". */
    private static final Pattern FORMAT_TAG = Pattern.compile("</?(?:i|em|b|small|sub|sup)>", Pattern.CASE_INSENSITIVE);

    private static String unquote(String value) {
        String v = value.trim();
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
            v = v.substring(1, v.length() - 1).replace("\"\"", "\"");
        }
        return FORMAT_TAG.matcher(v).replaceAll("").trim();
    }

    static void addStarComments(MappingData data, Map<String, String> stars) {
        for (MappingPair pair : data.getPairs()) {
            String star = stars.getOrDefault(pair.getPrimaryId(), "");
            pair.setComment("3".equals(star) ? THREE_STAR_COMMENT
                : "2".equals(star) ? TWO_STAR_COMMENT
                : "1".equals(star) ? ONE_STAR_COMMENT
                : NO_STAR_COMMENT);
        }
    }

    private static String formatId(String id) {
        if (id == null) return "";
        id = id.trim();
        if (id.isEmpty()) return "";
        if (!id.toUpperCase(Locale.ROOT).startsWith("CHEBI:")) {
            return "CHEBI:" + id;
        }
        return id;
    }
}
