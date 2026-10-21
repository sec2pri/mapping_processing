package org.sec2pri;

public class WithdrawnEntry {
    private final String secondaryId;
    private final String secondaryLabel;

    public WithdrawnEntry(String secondaryId, String secondaryLabel) {
        this.secondaryId = secondaryId;
        this.secondaryLabel = secondaryLabel;
    }

    public String getSecondaryId() { return secondaryId; }
    public String getSecondaryLabel() { return secondaryLabel; }
}
