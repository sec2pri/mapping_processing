package org.sec2pri;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class HmdbXml {

    public static void main(String[] args) {
        if (args.length < 3) {
            System.err.println("Usage: HmdbXml <secIdsFile_or_inputXml> <mainInputFile> <outputDir> [releaseVer] [releaseDate] [provider] [sysCode]");
            System.exit(1);
        }

        File inputFile = new File(args[1]);
        File outputDir = new File(args[2]);

        String releaseVer  = args.length > 3 ? args[3] : "current";
        // Fallback: HMDB 5.0 "All Metabolites" release date on https://hmdb.ca/downloads
        String releaseDate = args.length > 4 ? args[4] : "2021-11-17";
        String provider    = args.length > 5 ? args[5] : "https://hmdb.ca/";
        String sysCode     = args.length > 6 ? args[6] : "Ch";

        SourceConfig config = new SourceConfig(
            "HMDB",
            releaseVer,
            releaseDate,
            provider,
            sysCode,
            "HMDB"
        );
        MappingData mappingData = new MappingData();

        try (InputStream fileStream = new FileInputStream(inputFile);
             InputStream xmlStream = getXmlInputStream(inputFile, fileStream)) {

            // JDK 24+ ships jaxp.properties limits (100,000) that count even &amp; escapes;
            // HMDB has far more. Safe to lift: DTDs and external entities are disabled below.
            // Set as system properties, which every JDK since 7u45 reads and which take
            // precedence over jaxp.properties; the StAX factory of older JDKs (such as 11)
            // rejects these names as factory properties.
            System.setProperty("jdk.xml.maxGeneralEntitySizeLimit", "0");
            System.setProperty("jdk.xml.totalEntitySizeLimit", "0");
            XMLInputFactory factory = XMLInputFactory.newInstance();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

            XMLStreamReader reader = factory.createXMLStreamReader(xmlStream);

            String currentTag = "";
            String primaryId = null;
            String primaryName = null;
            String status = null;
            String updateDate = null;
            List<String> secondaryIds = new ArrayList<>();
            List<String> synonyms = new ArrayList<>();
            boolean insideMetabolite = false;
            boolean insideSecAccessions = false;
            boolean insideSynonyms = false;
            StringBuilder content = new StringBuilder();

            while (reader.hasNext()) {
                int event = reader.next();

                switch (event) {
                    case XMLStreamConstants.START_ELEMENT:
                        currentTag = reader.getLocalName();
                        content.setLength(0);

                        if ("metabolite".equals(currentTag)) {
                            insideMetabolite = true;
                            primaryId = null;
                            primaryName = null;
                            status = null;
                            updateDate = null;
                            secondaryIds.clear();
                            synonyms.clear();
                        } else if ("secondary_accessions".equals(currentTag)) {
                            insideSecAccessions = true;
                        } else if ("synonyms".equals(currentTag)) {
                            insideSynonyms = true;
                        }
                        break;

                    case XMLStreamConstants.CHARACTERS:
                        content.append(reader.getText());
                        break;

                    case XMLStreamConstants.END_ELEMENT:
                        String endTag = reader.getLocalName();
                        String text = content.toString().trim();

                        if (insideMetabolite) {
                            if ("accession".equals(endTag)) {
                                if (insideSecAccessions) {
                                    if (!text.isEmpty()) {
                                        secondaryIds.add(formatId(text));
                                    }
                                } else if (primaryId == null) {
                                    primaryId = formatId(text);
                                }
                            } else if ("name".equals(endTag) && !insideSynonyms && primaryName == null) {
                                primaryName = text;
                            } else if ("status".equals(endTag)) {
                                status = text;
                            } else if ("update_date".equals(endTag)) {
                                updateDate = text;
                            } else if ("synonym".equals(endTag) && insideSynonyms) {
                                if (!text.isEmpty()) {
                                    synonyms.add(text);
                                }
                            } else if ("secondary_accessions".equals(endTag)) {
                                insideSecAccessions = false;
                            } else if ("synonyms".equals(endTag)) {
                                insideSynonyms = false;
                            } else if ("metabolite".equals(endTag)) {
                                if (primaryId != null && !primaryId.isEmpty()) {
                                    boolean isWithdrawn = status != null && status.equalsIgnoreCase("withdrawn");
                                    if (isWithdrawn) {
                                        mappingData.getWithdrawnEntries().add(
                                            new WithdrawnEntry(primaryId, primaryName != null ? primaryName : "Withdrawn entry")
                                        );
                                    } else {
                                        mappingData.getPrimaryIds().add(primaryId);

                                        MappingData.Entity entity = mappingData.getEntities().computeIfAbsent(
                                            primaryId, MappingData.Entity::new
                                        );
                                        if (primaryName != null) {
                                            entity.primaryLabel = primaryName;
                                        }

                                        for (String secId : secondaryIds) {
                                            MappingPair pair = new MappingPair(primaryId, primaryName, secId, "");
                                            if (updateDate != null && !updateDate.isEmpty()) {
                                                pair.setComment("Record last updated on: " + updateDate);
                                            }
                                            mappingData.getPairs().add(pair);
                                        }

                                        for (String syn : synonyms) {
                                            if (!syn.isEmpty()) {
                                                entity.synonyms.add(syn);
                                            }
                                        }
                                    }
                                }
                                insideMetabolite = false;
                            }
                        }
                        break;
                }
            }

            OutputWriter.writeAll(mappingData, config, outputDir);

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static InputStream getXmlInputStream(File file, InputStream in) throws Exception {
        if (file.getName().endsWith(".zip")) {
            ZipInputStream zipIn = new ZipInputStream(in);
            ZipEntry entry;
            while ((entry = zipIn.getNextEntry()) != null) {
                if (entry.getName().endsWith(".xml")) {
                    return zipIn;
                }
            }
            throw new IllegalArgumentException("No XML entry found inside zip archive: " + file.getName());
        }
        return in;
    }

    /** HMDB IDs as HMDB writes them (HMDB0000001), like BridgeDb; SSSOM adds the HMDB: prefix. */
    private static String formatId(String rawId) {
        if (rawId == null || rawId.trim().isEmpty()) return "";
        String trimmed = rawId.trim();
        if (trimmed.toUpperCase().startsWith("HMDB:")) {
            trimmed = trimmed.substring("HMDB:".length());
        }
        return trimmed;
    }
}
