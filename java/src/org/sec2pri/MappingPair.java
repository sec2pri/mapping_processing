package org.sec2pri;

public class MappingPair {
    private final String primaryId;
    private final String primaryLabel;
    private final String secondaryId;
    private final String secondaryLabel;
    private String predicateId = "IAO:0100001";
    private String predicateLabel = "term replaced by";
    private String cardinality = "1:1";
    private String comment = "";

    public MappingPair(String primaryId, String primaryLabel, String secondaryId, String secondaryLabel) {
        this.primaryId = primaryId;
        this.primaryLabel = primaryLabel;
        this.secondaryId = secondaryId;
        this.secondaryLabel = secondaryLabel;
    }

    public String getPrimaryId() { return primaryId; }
    public String getPrimaryLabel() { return primaryLabel; }
    public String getSecondaryId() { return secondaryId; }
    public String getSecondaryLabel() { return secondaryLabel; }

    public String getPredicateId() { return predicateId; }
    public void setPredicateId(String predicateId) { this.predicateId = predicateId; }

    public String getPredicateLabel() { return predicateLabel; }
    public void setPredicateLabel(String predicateLabel) { this.predicateLabel = predicateLabel; }

    public String getCardinality() { return cardinality; }
    public void setCardinality(String cardinality) { this.cardinality = cardinality; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
}
