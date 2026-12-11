package org.sec2pri;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MappingData {
    public static final String WITHDRAWN = "WITHDRAWN";

    public static class Entity {
        public final String primaryId;
        public String primaryLabel = "";
        public final Set<String> synonyms = new LinkedHashSet<>();

        public Entity(String primaryId) {
            this.primaryId = primaryId;
        }

        public void setLabel(String label) {
            if (label != null && !label.trim().isEmpty()) {
                this.primaryLabel = label.trim();
            }
        }

        public void addSynonym(String synonym) {
            if (synonym != null && !synonym.trim().isEmpty()) {
                this.synonyms.add(synonym.trim());
            }
        }
    }

    private final Map<String, Entity> entities = new LinkedHashMap<>();
    private final List<MappingPair> pairs = new ArrayList<>();
    private final List<WithdrawnEntry> withdrawnEntries = new ArrayList<>();
    private final Set<String> primaryIds = new LinkedHashSet<>();

    public Entity entity(String primaryId) {
        Entity e = entities.computeIfAbsent(primaryId, Entity::new);
        if (!WITHDRAWN.equalsIgnoreCase(primaryId)) {
            primaryIds.add(primaryId);
        }
        return e;
    }

    public void addPair(String primaryId, String secondaryId) {
        addPair(primaryId, "", secondaryId, "");
    }

    public void addPair(String primaryId, String secondaryId, String secondaryLabel) {
        addPair(primaryId, "", secondaryId, secondaryLabel);
    }

    public void addPair(String primaryId, String primaryLabel, String secondaryId, String secondaryLabel) {
        MappingPair pair = new MappingPair(primaryId, primaryLabel, secondaryId, secondaryLabel);
        pairs.add(pair);
        if (primaryId != null && !primaryId.isEmpty() && !WITHDRAWN.equalsIgnoreCase(primaryId)) {
            primaryIds.add(primaryId);
            Entity e = entity(primaryId);
            if (primaryLabel != null && !primaryLabel.isEmpty() && (e.primaryLabel == null || e.primaryLabel.isEmpty())) {
                e.setLabel(primaryLabel);
            }
        }
    }

    public void addWithdrawn(String secondaryId, String secondaryLabel) {
        withdrawnEntries.add(new WithdrawnEntry(secondaryId, secondaryLabel));
    }

    /**
     * Removes repeated secondary-primary pairs and repeated withdrawn IDs, keeping the first
     * occurrence. Upstream files sometimes list the same entry twice (e.g. A6NEA5 in UniProt's
     * delac_sp.txt). Runs before cardinalities are computed, so a repeated pair is not counted
     * as a merge, and every output file and count is written from the same deduplicated data.
     *
     * @return {removed pairs, removed withdrawn IDs}
     */
    public int[] removeDuplicates() {
        Set<String> seen = new HashSet<>();
        int pairsBefore = pairs.size();
        pairs.removeIf(p -> !seen.add(p.getPrimaryId() + "\t" + p.getSecondaryId()));
        seen.clear();
        int withdrawnBefore = withdrawnEntries.size();
        withdrawnEntries.removeIf(w -> !seen.add(w.getSecondaryId()));
        return new int[] {pairsBefore - pairs.size(), withdrawnBefore - withdrawnEntries.size()};
    }

    /**
     * Evaluates relationship counts across all mapped pairs to assign:
     * - n:1 (Multiple secondary IDs merged into one primary ID)
     * - 1:n (Single secondary ID split into multiple primary IDs)
     * - 1:1 (Single replacement)
     */
    public void computeCardinalities() {
        Map<String, Set<String>> priToSecMap = new LinkedHashMap<>();
        Map<String, Set<String>> secToPriMap = new LinkedHashMap<>();

        // 1. Index mapping relationships
        for (MappingPair pair : pairs) {
            String priId = pair.getPrimaryId();
            String secId = pair.getSecondaryId();
            if (priId != null && !priId.isEmpty() && !WITHDRAWN.equalsIgnoreCase(priId)) {
                priToSecMap.computeIfAbsent(priId, k -> new LinkedHashSet<>()).add(secId);
                secToPriMap.computeIfAbsent(secId, k -> new LinkedHashSet<>()).add(priId);
            }
        }

        // 2. Assign dynamic cardinality, predicate, and comment
        for (MappingPair pair : pairs) {
            String secId = pair.getSecondaryId();
            String priId = pair.getPrimaryId();

            Set<String> targetPris = secToPriMap.get(secId);
            Set<String> sourceSecs = priToSecMap.get(priId);

            if (targetPris != null && targetPris.size() > 1) {
                pair.setPredicateId("oboInOwl:consider");
                pair.setPredicateLabel("");
                pair.setCardinality("1:n");
                pair.setComment(appendComment(pair.getComment(), "ID (subject) is split into multiple."));
            } else if (sourceSecs != null && sourceSecs.size() > 1) {
                pair.setPredicateId("IAO:0100001");
                pair.setPredicateLabel("term replaced by");
                pair.setCardinality("n:1");
                pair.setComment(appendComment(pair.getComment(), "This ID (subject) and other ID(s) are merged into one ID."));
            } else {
                pair.setPredicateId("IAO:0100001");
                pair.setPredicateLabel("term replaced by");
                pair.setCardinality("1:1");
            }
        }
    }

    private static String appendComment(String existingComment, String additionalComment) {
        if (existingComment == null || existingComment.isEmpty()) return additionalComment;
        return existingComment + " " + additionalComment;
    }

    public Map<String, Entity> getEntities() { return entities; }
    public List<MappingPair> getPairs() { return pairs; }
    public List<WithdrawnEntry> getWithdrawnEntries() { return withdrawnEntries; }
    public Set<String> getPrimaryIds() { return primaryIds; }
}
