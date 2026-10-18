package org.sec2pri;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class MappingData {
    static final String WITHDRAWN = "Entry Withdrawn";

    static final class Entity {
        final String primaryId;
        String primaryLabel = "";
        final Set<String> synonyms = new LinkedHashSet<>();

        Entity(String primaryId) { this.primaryId = clean(primaryId); }
        void setLabel(String label) { if (!clean(label).isEmpty()) primaryLabel = clean(label); }
        void addSynonym(String value) {
            String v = clean(value);
            if (!v.isEmpty() && !"-".equals(v) && !v.equals(primaryLabel)) synonyms.add(v);
        }
    }

    static final class Pair {
        final String primaryId;
        final String primaryLabel;
        final String secondaryId;
        final String secondaryLabel;

        Pair(String primaryId, String primaryLabel, String secondaryId, String secondaryLabel) {
            this.primaryId = clean(primaryId);
            this.primaryLabel = clean(primaryLabel);
            this.secondaryId = clean(secondaryId);
            this.secondaryLabel = clean(secondaryLabel);
        }
        boolean withdrawn() { return WITHDRAWN.equals(primaryId); }
        String key() { return secondaryId + "\t" + primaryId; }
    }

    private final Map<String, Entity> entities = new LinkedHashMap<>();
    private final Map<String, Pair> pairs = new LinkedHashMap<>();

    Entity entity(String primaryId) {
        String id = clean(primaryId);
        if (id.isEmpty() || WITHDRAWN.equals(id)) return null;
        return entities.computeIfAbsent(id, Entity::new);
    }

    void addPair(String primaryId, String secondaryId) {
        addPair(primaryId, "", secondaryId, "");
    }

    void addPair(String primaryId, String primaryLabel, String secondaryId, String secondaryLabel) {
        Pair pair = new Pair(primaryId, primaryLabel, secondaryId, secondaryLabel);
        if (pair.secondaryId.isEmpty() || pair.primaryId.isEmpty() || pair.primaryId.equals(pair.secondaryId)) return;
        pairs.putIfAbsent(pair.key(), pair);
        if (!pair.withdrawn()) {
            Entity entity = entity(pair.primaryId);
            entity.setLabel(pair.primaryLabel);
        }
    }

    Collection<Entity> entities() { return entities.values(); }
    Collection<Pair> pairs() { return pairs.values(); }

    Map<String, Integer> objectsPerSubject() {
        Map<String, Set<String>> values = new LinkedHashMap<>();
        for (Pair pair : pairs.values()) {
            if (!pair.withdrawn()) values.computeIfAbsent(pair.secondaryId, k -> new LinkedHashSet<>()).add(pair.primaryId);
        }
        return sizes(values);
    }

    Map<String, Integer> subjectsPerObject() {
        Map<String, Set<String>> values = new LinkedHashMap<>();
        for (Pair pair : pairs.values()) {
            if (!pair.withdrawn()) values.computeIfAbsent(pair.primaryId, k -> new LinkedHashSet<>()).add(pair.secondaryId);
        }
        return sizes(values);
    }

    private static Map<String, Integer> sizes(Map<String, Set<String>> values) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> entry : values.entrySet()) result.put(entry.getKey(), entry.getValue().size());
        return result;
    }

    static String clean(String value) { return value == null ? "" : value.trim(); }
}
