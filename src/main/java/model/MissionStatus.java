package model;

// Whether a mission can take new agents (Homework 8, feature b).
public enum MissionStatus {
    ACTIVE("Active"),
    INACTIVE("Inactive");

    private final String label;

    MissionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}