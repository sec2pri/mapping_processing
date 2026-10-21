package org.sec2pri;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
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
        String releaseDate = args.length > 4 ? args[4] : "2026-01-01";
        String provider    = args.length > 5 ? args[5] : "https://hmdb.ca/";
        String sysCode     = args.length > 6 ? args[6] : "Ch";

        SourceConfig config = new SourceConfig("HMDB", sysCode, releaseVer, releaseDate, provider, "HMDB_metabolite2synonym.tsv");
        MappingData mappingData = new MappingData();

        try (InputStream fileStream = new FileInputStream(inputFile);
             InputStream xmlStream = getXmlInputStream(inputFile, fileStream)) {

            XMLInputFactory factory = XMLInputFactory.newInstance();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);

            XMLStreamReader reader = factory.createXMLStreamReader(xmlStream);

            String currentTag = "";
            String primaryId = null;
            String primaryName = null;
            String status = null;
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
                                        addWithdrawn(mappingData, primaryId, primaryName != null ? primaryName : "Withdrawn entry");
                                    } else {
                                        addPrimary(mappingData, primaryId, primaryName);
                                        for (String secId : secondaryIds) {
                                            addPairMapping(mappingData, primaryId, primaryName, secId, "semapv:replace", "replaced by");
                                        }
                                        for (String syn : synonyms) {
                                            addSynonymToEntity(mappingData, primaryId, syn);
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
            System.out.println("HMDB processing complete. Output written to: " + outputDir.getAbsolutePath());

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(1);
        }
    }

    private static void addPrimary(MappingData data, String primaryId, String name) {
        data.getPrimaryIds().add(primaryId);
        getOrCreateEntity(data, primaryId, name);
    }

    private static void addWithdrawn(MappingData data, String secondaryId, String label) {
        try {
            data.getWithdrawnEntries().add(new WithdrawnEntry(secondaryId, label));
        } catch (Throwable t) {
            try {
                Constructor<WithdrawnEntry> c = WithdrawnEntry.class.getDeclaredConstructor(String.class);
                data.getWithdrawnEntries().add(c.newInstance(secondaryId));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private static void addPairMapping(MappingData data, String priId, String priLabel, String secId, String predId, String predLabel) {
        try {
            data.getPairs().add(new MappingPair(priId, priLabel, secId, "", predId, predLabel, ""));
        } catch (Throwable t1) {
            try {
                data.getPairs().add(new MappingPair(priId, secId, predId, predLabel));
            } catch (Throwable t2) {
                try {
                    data.getPairs().add(new MappingPair(priId, secId));
                } catch (Throwable t3) {
                    t3.printStackTrace();
                }
            }
        }
    }

    private static void addSynonymToEntity(MappingData data, String primaryId, String synonym) {
        MappingData.Entity entity = getOrCreateEntity(data, primaryId, null);
        if (entity != null && synonym != null && !synonym.isEmpty()) {
            entity.synonyms.add(synonym);
        }
    }

    private static MappingData.Entity getOrCreateEntity(MappingData data, String primaryId, String label) {
        MappingData.Entity entity = data.getEntities().get(primaryId);
        if (entity == null) {
            try {
                Constructor<MappingData.Entity> c = MappingData.Entity.class.getDeclaredConstructor(String.class);
                c.setAccessible(true);
                entity = c.newInstance(primaryId);
            } catch (Exception e) {
                try {
                    Constructor<MappingData.Entity> c = MappingData.Entity.class.getDeclaredConstructor();
                    c.setAccessible(true);
                    entity = c.newInstance();
                    entity.primaryId = primaryId;
                } catch (Exception ex) {
                    ex.printStackTrace();
                    return null;
                }
            }
            data.getEntities().put(primaryId, entity);
        }
        if (label != null && !label.isEmpty()) {
            entity.primaryLabel = label;
        }
        return entity;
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

    private static String formatId(String rawId) {
        if (rawId == null || rawId.trim().isEmpty()) return "";
        String trimmed = rawId.trim();
        if (trimmed.toUpperCase().startsWith("HMDB:")) {
            return trimmed;
        }
        return "HMDB:" + trimmed;
    }
}
