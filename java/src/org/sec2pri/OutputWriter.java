package org.sec2pri;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class OutputWriter {

    public static void writeAll(MappingData mappingData, SourceConfig config, File outputDir) throws IOException {
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }

        writePrimaryIds(mappingData, config, outputDir);
        writeSecID2PriID(mappingData, config, outputDir);
        writeName2Synonym(mappingData, config, outputDir);
        writeSssom(mappingData, config, outputDir);
        writeBridgeDb(mappingData, config, outputDir);
    }

    private static void writeSssom(MappingData mappingData, SourceConfig config, File outputDir) throws IOException {
        File sssomFile = new File(outputDir, config.getSourceName() + "_secID2priID.sssom.tsv");

        // Format mapping set ID and Title according to Option 1
        String mappingSetId = String.format("%s-sec2pri-%s-%s",
            config.getSourceName().toLowerCase(),
            config.getSystemCode(),
            config.getReleaseDate()
        );

        String mappingSetTitle = String.format("%s (%s) Secondary-to-Primary Identifier Mapping Set",
            config.getSourceName(),
            config.getSystemCode()
        );

        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(sssomFile), StandardCharsets.UTF_8))) {

            // Header metadata
            writer.write("# mapping_set_id: " + mappingSetId + "\n");
            writer.write("# mapping_set_title: " + mappingSetTitle + "\n");
            writer.write("# mapping_set_version: " + config.getReleaseVersion() + "\n");
            writer.write("# mapping_date: " + config.getReleaseDate() + "\n");
            writer.write("# mapping_provider: " + config.getProvider() + "\n");
            writer.write("# subject_type: Entity\n");
            writer.write("# object_type: Entity\n");
            
            // TSV Column Headers
            writer.write("subject_id\tpredicate_id\tobject_id\tmapping_justification\tpredicate_label\n");

            // Mapping rows
            for (MappingPair pair : mappingData.getPairs()) {
                writer.write(String.format("%s\t%s\t%s\tsemapv:UnspecifiedMatching\t%s\n",
                    pair.getSecondaryId(),
                    pair.getPredicateId(),
                    pair.getPrimaryId(),
                    pair.getPredicateLabel()
                ));
            }
        }
    }

    private static void writePrimaryIds(MappingData mappingData, SourceConfig config, File outputDir) throws IOException {
        File file = new File(outputDir, config.getSourceName() + "_priIDs.tsv");
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("primaryID\n");
            for (String priId : mappingData.getPrimaryIds()) {
                writer.write(priId + "\n");
            }
        }
    }

    private static void writeSecID2PriID(MappingData mappingData, SourceConfig config, File outputDir) throws IOException {
        File file = new File(outputDir, config.getSourceName() + "_secID2priID.tsv");
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("primaryID\tsecondaryID\n");
            for (MappingPair pair : mappingData.getPairs()) {
                writer.write(pair.getPrimaryId() + "\t" + pair.getSecondaryId() + "\n");
            }
            for (WithdrawnEntry entry : mappingData.getWithdrawnEntries()) {
                writer.write("WITHDRAWN\t" + entry.getAccession() + "\n");
            }
        }
    }

    private static void writeName2Synonym(MappingData mappingData, SourceConfig config, File outputDir) throws IOException {
        File file = new File(outputDir, config.getSynonymFileName());
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            writer.write("primaryID\tname\tsynonym\n");
            for (var entry : mappingData.getEntities().entrySet()) {
                String priId = entry.getKey();
                MappingData.Entity entity = entry.getValue();
                String name = entity.primaryLabel != null ? entity.primaryLabel : "";
                for (String syn : entity.synonyms) {
                    writer.write(priId + "\t" + name + "\t" + syn + "\n");
                }
            }
        }
    }

    private static void writeBridgeDb(MappingData mappingData, SourceConfig config, File outputDir) throws IOException {
        File file = new File(outputDir, config.getSourceName() + "_secID2priID.bridge");
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            for (MappingPair pair : mappingData.getPairs()) {
                writer.write(pair.getSecondaryId() + "\t" + pair.getPrimaryId() + "\n");
            }
        }
    }
}
