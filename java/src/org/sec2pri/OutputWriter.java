package org.sec2pri;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bridgedb.BridgeDb;
import org.bridgedb.DataSource;
import org.bridgedb.IDMapperException;
import org.bridgedb.Xref;
import org.bridgedb.bio.DataSourceTxt;
import org.bridgedb.rdb.construct.DBConnector;
import org.bridgedb.rdb.construct.DataDerby;
import org.bridgedb.rdb.construct.GdbConstruct;
import org.bridgedb.rdb.construct.GdbConstructImpl4;

final class OutputWriter {
    private OutputWriter() {}

    static void writeAll(MappingData data, SourceConfig config, File outputDir)
            throws IOException, IDMapperException, ClassNotFoundException {
        prepare(outputDir);
        writePrimary(data, config, new File(outputDir, config.sourceName + "_priIDs.tsv"));
        writePairs(data, config, new File(outputDir, config.sourceName + "_secID2priID.tsv"));
        writeNames(data, config, new File(outputDir, config.sourceName + "_name2synonym.tsv"));
        writeSssom(data, config, new File(outputDir, config.sourceName + "_secID2priID.sssom.tsv"));
        writeBridgeDb(data, config, new File(outputDir, config.sourceName + "_secID2priID.bridge"));
    }

    private static void writePrimary(MappingData data, SourceConfig config, File file) throws IOException {
        try (BufferedWriter out = writer(file)) {
            row(out, "primaryID");
            for (MappingData.Entity entity : data.entities()) {
                row(out, config.curie(entity.primaryId));
            }
        }
    }

    private static void writePairs(MappingData data, SourceConfig config, File file) throws IOException {
        try (BufferedWriter out = writer(file)) {
            row(out, "primaryID", "secondaryID");
            for (MappingData.Pair pair : data.pairs()) {
                row(out, config.curie(pair.primaryId), config.curie(pair.secondaryId));
            }
        }
    }

    private static void writeNames(MappingData data, SourceConfig config, File file) throws IOException {
        try (BufferedWriter out = writer(file)) {
            row(out, "primaryID", "name", "synonym");
            for (MappingData.Entity entity : data.entities()) {
                if (entity.primaryLabel.isEmpty() && entity.synonyms.isEmpty()) continue;
                String formattedId = config.curie(entity.primaryId);
                if (entity.synonyms.isEmpty()) {
                    row(out, formattedId, entity.primaryLabel, "");
                } else {
                    for (String synonym : entity.synonyms) {
                        row(out, formattedId, entity.primaryLabel, synonym);
                    }
                }
            }
        }
    }

private static void writeSssom(MappingData data, SourceConfig config, File file) throws IOException {
        Map<String, Integer> objectsPerSubject = data.objectsPerSubject();
        Map<String, Integer> subjectsPerObject = data.subjectsPerObject();
        try (BufferedWriter out = writer(file)) {
            out.write("# curie_map:\n");
            for (Map.Entry<String, String> entry : config.curieMap.entrySet()) {
                out.write("#   " + entry.getKey() + ": \"" + metadata(entry.getValue()) + "\"\n");
            }
            meta(out, "mapping_set_id", config.mappingSetId);
            meta(out, "mapping_set_description", config.mappingSetDescription);
            meta(out, "mapping_provider", config.mappingProvider);
            meta(out, "license", config.license);
            meta(out, "mapping_date", config.mappingDate);
            meta(out, "comment", config.comment);
            out.newLine();
            row(out, "subject_id", "subject_label", "predicate_id", "object_id", "object_label", "mapping_cardinality");

            for (MappingData.Pair pair : data.pairs()) {
                String cardinality;
                if (pair.withdrawn()) cardinality = "1:0";
                else {
                    int objectCount = objectsPerSubject.getOrDefault(pair.secondaryId, 1);
                    int subjectCount = subjectsPerObject.getOrDefault(pair.primaryId, 1);
                    if (objectCount == 1 && subjectCount == 1) cardinality = "1:1";
                    else if (objectCount > 1 && subjectCount == 1) cardinality = "1:n";
                    else if (objectCount == 1) cardinality = "n:1";
                    else cardinality = "n:n";
                }
                String predicate = ("1:n".equals(cardinality) || "n:n".equals(cardinality) || "1:0".equals(cardinality))
                        ? "oboInOwl:consider" : "IAO:0100001";

                MappingData.Entity entity = data.entity(pair.primaryId);
                String objLabel = (entity != null && !entity.primaryLabel.isEmpty()) ? entity.primaryLabel : pair.primaryLabel;

                row(out, config.curie(pair.secondaryId), pair.secondaryLabel, predicate,
                        pair.withdrawn() ? "" : config.curie(pair.primaryId), objLabel, cardinality);
            }
        }
    }

    private static void writeBridgeDb(MappingData data, SourceConfig config, File file)
            throws IDMapperException, ClassNotFoundException {
        Class.forName("org.apache.derby.jdbc.EmbeddedDriver");
        DataSourceTxt.init();
        DataSource ds = DataSource.getExistingBySystemCode(config.systemCode);
        if (ds == null) throw new IllegalArgumentException("Unknown BridgeDb system code: " + config.systemCode);
        GdbConstruct db = new GdbConstructImpl4(file.getAbsolutePath(), new DataDerby(), DBConnector.PROP_RECREATE);
        db.createGdbTables();
        db.preInsert();
        db.setInfo("BUILDDATE", new SimpleDateFormat("yyyyMMdd").format(new Date()));
        db.setInfo("DATASOURCENAME", config.sourceName);
        db.setInfo("DATASOURCEVERSION", config.version);
        db.setInfo("BRIDGEDBVERSION", BridgeDb.getVersion());
        db.setInfo("DATATYPE", "Identifiers");
        Set<Xref> added = new HashSet<>();
        Map<String, Xref> primary = new java.util.LinkedHashMap<>();
        for (MappingData.Entity entity : data.entities()) {
            String formattedId = config.curie(entity.primaryId);
            Xref px = new Xref(formattedId, ds);
            primary.put(entity.primaryId, px);
            add(db, added, px);
            db.addLink(px, px);
            if (!entity.primaryLabel.isEmpty()) db.addAttribute(px, "Synonym", entity.primaryLabel);
            for (String synonym : entity.synonyms) db.addAttribute(px, "Synonym", synonym);
        }
        for (MappingData.Pair pair : data.pairs()) {
            if (pair.withdrawn()) continue;
            Xref px = primary.get(pair.primaryId);
            if (px == null) continue;
            Xref sx = new Xref(config.curie(pair.secondaryId), ds, false);
            add(db, added, sx);
            db.addLink(px, sx);
        }
        db.commit();
        db.finalize();
    }

    private static void add(GdbConstruct db, Set<Xref> added, Xref xref) throws IDMapperException {
        if (added.add(xref)) db.addGene(xref);
    }

    private static void prepare(File dir) throws IOException {
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("Cannot create output directory: " + dir);
        if (!dir.isDirectory()) throw new IOException("Not a directory: " + dir);
    }

    private static BufferedWriter writer(File file) throws IOException {
        return Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8);
    }

    private static void row(BufferedWriter out, String... values) throws IOException {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) out.write('\t');
            out.write(tsv(values[i]));
        }
        out.newLine();
    }

    private static String tsv(String value) {
        return value == null ? "" : value.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ');
    }

    private static void meta(BufferedWriter out, String key, String value) throws IOException {
        if (value != null && !value.isEmpty()) out.write("# " + key + ": \"" + metadata(value) + "\"\n");
    }

    private static String metadata(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}
