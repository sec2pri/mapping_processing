package org.sec2pri;

import java.io.*;
import java.util.*;
import java.util.regex.*;

public final class ChebiSdf {
    private static final Pattern HEADER = Pattern.compile("^>\\s*<([^>]+)>.*");

    private ChebiSdf() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 5) throw new IllegalArgumentException("Usage: ChebiSdf <input.sdf> <outputDir> <version> <date> <provider>");
        MappingData data = parse(new File(args[0]));
        OutputWriter.writeAll(data, new SourceConfig("ChEBI", "Ce", args[2], "CHEBI", args[3], args[4]), new File(args[1]));
    }

    static MappingData parse(File file) throws IOException {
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
                    record(props, data);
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
            if (!props.isEmpty()) record(props, data);
        }
        return data;
    }

    private static void record(Map<String, List<String>> p, MappingData data) {
        String id = first(p, "CHEBI ID");
        if (id.isEmpty()) return;

        MappingData.Entity e = data.entity(id);
        String label = first(p, "CHEBI NAME", "NAME");
        e.setLabel(label);

        for (String s : values(p, "SECONDARY CHEBI ID", "SECONDARY ID")) {
            data.addPair(id, label, s, "");
        }
        for (String s : values(p, "SYNONYM", "SYNONYMS")) {
            e.addSynonym(s);
        }
    }

    private static void store(Map<String, List<String>> p, String k, List<String> v) {
        if (k != null && !v.isEmpty()) {
            p.computeIfAbsent(k, x -> new ArrayList<>()).addAll(v);
        }
    }

    private static List<String> values(Map<String, List<String>> p, String... keys) {
        List<String> r = new ArrayList<>();
        for (String k : keys) {
            r.addAll(p.getOrDefault(norm(k), Collections.emptyList()));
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
