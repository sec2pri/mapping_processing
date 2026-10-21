package org.sec2pri;

import java.util.ArrayList;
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

    // 2-parameter overload for preprocessors calling addPair(primaryId, secondaryId)
    public void addPair(String primaryId, String secondaryId) {
        addPair(primaryId, "", secondaryId, "");
    }

    // 3-parameter overload for preprocessors calling addPair(primaryId, secondaryId, secondaryLabel)
    public void addPair(String primaryId, String secondaryId, String secondaryLabel) {
        addPair(primaryId, "", secondaryId, secondaryLabel);
    }

    // Canonical 4-parameter method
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

    public Map<String, Entity> getEntities() { return entities; }
    public List<MappingPair> getPairs() { return pairs; }
    public List<WithdrawnEntry> getWithdrawnEntries() { return withdrawnEntries; }
    public Set<String> getPrimaryIds() { return primaryIds; }
}
