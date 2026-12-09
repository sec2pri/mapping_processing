package org.sec2pri;

import java.io.*;
import java.util.*;
import java.util.regex.*;

public final class ChebiSdf {
    private static final Pattern HEADER = Pattern.compile("^\\s*>\\s*<([^>]+)>.*");

    private ChebiSdf() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 6) {
            throw new IllegalArgumentException(
                "Usage: ChebiSdf <input.sdf> <secondary_ids.tsv> <outputDir> <version> <date> <provider>"
            );
        }
        
        File sdfFile = new File(args[0]);
        File secIdsFile = new File(args[1]);
        File outputDir = new File(args[2]);
        String version = args[3];
        String date = args[4];
        String provider = args[5];

        MappingData data = parseSdf(sdfFile);
        parseSecondaryIds(secIdsFile, data);

        SourceConfig config = new SourceConfig(
            "ChEBI",
            version,
            date,
            provider,
            "Ce",
            "CHEBI"
        );
        OutputWriter.writeAll(data, config, outputDir);
    }

    static MappingData parseSdf(File file) throws IOException {
        MappingData data = new MappingData();
        try (BufferedReader in = new BufferedReader(new FileReader(file))) {
            Map<String, List<String>> props = new LinkedHashMap<>();
            String key = null;
            List<String> values = new ArrayList<>();
            String line;

            while ((line = in.readLine()) != null) {
                String trimmed = line.trim();
                if ("$$$$".equals(trimmed)) {
                    store(props, key, values);
                    recordSdf(props, data);
                    props.clear();
                    key = null;
                    values = new ArrayList<>();
                    continue;
                }

                Matcher m = HEADER.matcher(line);
                if (m.matches()) {
                    store(props, key, values);
                    key = norm(m.group(1));
                    values = new ArrayList<>();
                } else if (key != null) {
                    if (!trimmed.isEmpty()) {
                        values.add(trimmed);
                    }
                }
            }
            store(props, key, values);
            if (!props.isEmpty()) recordSdf(props, data);
        }
        return data;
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

    private static void recordSdf(Map<String, List<String>> p, MappingData data) {
        String rawId = first(p, "CHEBI ID", "ID");
        if (rawId.isEmpty()) return;
        String id = formatId(rawId);

        MappingData.Entity e = data.entity(id);
        String label = first(p, "CHEBI NAME", "NAME");
        if (e != null) {
            e.setLabel(label);
        }

        List<String> secIds = values(p, "SECONDARY CHEBI ID", "SECONDARY CHEBI IDS", "SECONDARY ID", "SECONDARY IDS");
        for (String s : secIds) {
            data.addPair(id, label, formatId(s), "");
        }

        List<String> synonyms = values(p, "SYNONYM", "SYNONYMS", "IUPAC NAME", "IUPAC NAMES");
        if (e != null) {
            for (String s : synonyms) {
                e.addSynonym(s);
            }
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

    private static void store(Map<String, List<String>> p, String k, List<String> v) {
        if (k != null && !v.isEmpty()) {
            p.computeIfAbsent(k, x -> new ArrayList<>()).addAll(v);
        }
    }

    private static List<String> values(Map<String, List<String>> p, String... keys) {
        List<String> r = new ArrayList<>();
        for (String k : keys) {
            List<String> vals = p.get(norm(k));
            if (vals != null) r.addAll(vals);
        }
        return r;
    }

    private static String first(Map<String, List<String>> p, String... keys) {
        List<String> v = values(p, keys);
        return v.isEmpty() ? "" : v.get(0);
    }

    private static String norm(String s) {
        return s.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
    }
}
