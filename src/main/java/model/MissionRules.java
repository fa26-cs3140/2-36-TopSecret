package model;

// Rules a mission operates under (Homework 8, feature a).
public enum MissionRules {
    MOSCOW("Moscow Rules"),
    LONDON("London Rules");

    private final String label;

    MissionRules(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}