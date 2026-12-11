package org.sec2pri;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.GZIPInputStream;

/**
 * UniProtKB secondary-to-primary mappings.
 *
 * <p>sec_ac.txt covers all of UniProtKB (Swiss-Prot and TrEMBL), so every mapping is kept and
 * gets a comment naming the section its primary ID belongs to, decided by whether that ID is in
 * the Swiss-Prot FASTA. Users can filter the SSSOM comment column on it. delac_sp.txt lists
 * deleted Swiss-Prot accessions; those become withdrawn entries.
 *
 * <p>uniprot_sprot.dat fills the name2synonym file for Swiss-Prot entries: the recommended
 * protein name (DE RecName Full) is the name; the other protein names (short, alternative,
 * CD antigen, INN, allergen, biotech) and the gene names, gene synonyms, ordered locus names and
 * ORF names (GN) are synonyms, and so are EC numbers, written as "EC 1.2.3.4". EC numbers are
 * also taken from the domains and chains in DE Includes:/Contains:, since they describe this
 * entry's activities; the names of those domains and chains are left out. TrEMBL primary IDs get
 * no names: the TrEMBL files are too large to process.
 */
public final class UniProtTxt {
    static final String SWISS_PROT_COMMENT = "Primary ID from UniProtKB/Swiss-Prot (reviewed).";
    static final String TREMBL_COMMENT = "Primary ID from UniProtKB/TrEMBL (unreviewed).";

    private static final int SEC_AC_HEADER_LINES = 31;
    private static final int DELAC_SP_HEADER_LINES = 27;
    /** ECO evidence tags, e.g. "{ECO:0000255|HAMAP-Rule:MF_01234}". */
    private static final Pattern EVIDENCE = Pattern.compile("\\s*\\{[^}]*\\}");
    /** One "Key=value;" item of a DE line. */
    private static final Pattern DE_ITEM = Pattern.compile("(\\w+)=([^;]*);");
    /** Start of a DE block, e.g. "RecName:"; indented lines without one continue the block. */
    private static final Pattern DE_BLOCK = Pattern.compile("^\\s*(\\w+):(.*)$");
    private static final Set<String> DE_SYNONYM_KEYS =
        new HashSet<>(Arrays.asList("Full", "Short", "CD_antigen", "INN", "Allergen", "Biotech"));
    private static final Set<String> GN_KEYS =
        new HashSet<>(Arrays.asList("Name", "Synonyms", "OrderedLocusNames", "ORFNames"));

    private UniProtTxt() {}

    public static void main(String[] a) throws Exception {
        if (a.length != 9) {
            throw new IllegalArgumentException(
                "Usage: UniProtTxt <fasta[.gz]> <delac_sp.txt> <sec_ac.txt> <sprot.dat[.gz]> <outputDir> <version> <date> <provider> <systemCode>");
        }
        MappingData d = new MappingData();
        Set<String> swissProt = fasta(a[0], d);
        secondary(a[2], d, swissProt);
        deleted(a[1], d);
        names(a[3], d);
        OutputWriter.writeAll(d, new SourceConfig("UniProt", a[5], a[6], a[7], a[8], "UniProtKB"), new File(a[4]));
    }

    /** Registers every Swiss-Prot accession (">sp|ACCESSION|...") and returns them. */
    private static Set<String> fasta(String f, MappingData d) throws IOException {
        Set<String> accessions = new HashSet<>();
        try (BufferedReader r = text(f)) {
            String l;
            while ((l = r.readLine()) != null) {
                if (!l.startsWith(">")) continue;
                int p = l.indexOf('|');
                int q = p < 0 ? -1 : l.indexOf('|', p + 1);
                if (q > p + 1) {
                    String accession = l.substring(p + 1, q);
                    d.entity(accession);
                    accessions.add(accession);
                }
            }
        }
        return accessions;
    }

    /** sec_ac.txt: "secondary  primary" per line after the header, for all of UniProtKB. */
    private static void secondary(String f, MappingData d, Set<String> swissProt) throws IOException {
        try (BufferedReader r = text(f)) {
            String l;
            int n = 0;
            while ((l = r.readLine()) != null) {
                if (++n <= SEC_AC_HEADER_LINES) continue;
                String[] x = l.trim().split("\\s+");
                if (x.length < 2) continue;
                String secondaryId = x[0];
                String primaryId = x[1];
                d.addPair(primaryId, secondaryId);
                List<MappingPair> pairs = d.getPairs();
                pairs.get(pairs.size() - 1)
                    .setComment(swissProt.contains(primaryId) ? SWISS_PROT_COMMENT : TREMBL_COMMENT);
            }
        }
    }

    /** delac_sp.txt: one deleted Swiss-Prot accession per line after the header. */
    private static void deleted(String f, MappingData d) throws IOException {
        try (BufferedReader r = text(f)) {
            String l;
            int n = 0;
            while ((l = r.readLine()) != null) {
                if (++n <= DELAC_SP_HEADER_LINES) continue;
                String x = l.trim();
                if (x.matches("[A-Za-z0-9]+")) d.addWithdrawn(x, "");
            }
        }
    }

    /** uniprot_sprot.dat: one record per entry, ended by "//". */
    private static void names(String f, MappingData d) throws IOException {
        try (BufferedReader r = text(f)) {
            String accession = null;
            List<String> de = new ArrayList<>();
            StringBuilder gn = new StringBuilder();
            String l;
            while ((l = r.readLine()) != null) {
                if (l.startsWith("AC   ")) {
                    if (accession == null) accession = l.substring(5).split(";")[0].trim();
                } else if (l.startsWith("DE   ")) {
                    de.add(l.substring(5));
                } else if (l.startsWith("GN   ")) {
                    gn.append(l.substring(5)).append(' ');
                } else if (l.startsWith("//")) {
                    addNames(d, accession, de, gn.toString());
                    accession = null;
                    de.clear();
                    gn.setLength(0);
                }
            }
        }
    }

    private static void addNames(MappingData d, String accession, List<String> de, String gn) {
        if (accession == null) return;
        MappingData.Entity e = d.getEntities().get(accession);
        if (e == null) return;  // only entries of the Swiss-Prot FASTA of this release
        List<String> synonyms = new ArrayList<>();

        // DE: "RecName: Full=...;" starts a block; indented lines ("         Short=...;") continue it.
        // After "Includes:" or "Contains:" the blocks describe domains or chains of this entry.
        String block = "";
        boolean subSection = false;
        for (String line : de) {
            String content = EVIDENCE.matcher(line).replaceAll("");
            Matcher header = DE_BLOCK.matcher(content);
            if (header.matches()) {
                block = header.group(1);
                content = header.group(2);
                if (block.equals("Includes") || block.equals("Contains")) subSection = true;
            }
            if (!block.equals("RecName") && !block.equals("AltName")) continue;  // skip Flags, SubName
            Matcher m = DE_ITEM.matcher(content);
            while (m.find()) {
                String key = m.group(1);
                String value = m.group(2).trim();
                if (key.equals("EC")) {
                    synonyms.add("EC " + value);
                } else if (subSection) {
                    continue;  // names of domains and chains are not names of this entry
                } else if (block.equals("RecName") && key.equals("Full") && e.primaryLabel.isEmpty()) {
                    e.setLabel(value);
                } else if (DE_SYNONYM_KEYS.contains(key)) {
                    synonyms.add(value);
                }
            }
        }

        // GN: "Name=X; Synonyms=A, B; ORFNames=C;" per gene, genes separated by "and".
        for (String item : EVIDENCE.matcher(gn).replaceAll("").split(";")) {
            String token = item.trim().replaceFirst("^and\\s+", "");
            int eq = token.indexOf('=');
            if (eq < 0 || !GN_KEYS.contains(token.substring(0, eq))) continue;
            for (String value : token.substring(eq + 1).split(",")) synonyms.add(value.trim());
        }

        for (String synonym : synonyms) {
            if (!synonym.isEmpty() && !synonym.equals(e.primaryLabel)) e.addSynonym(synonym);
        }
    }

    private static BufferedReader text(String f) throws IOException {
        InputStream in = new FileInputStream(f);
        if (f.endsWith(".gz")) in = new GZIPInputStream(in);
        return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
    }
}
