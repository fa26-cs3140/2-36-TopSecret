package model;

// One line of an agent's mission history (HW8 feature h): a mission the agent
// was assigned to, when the assignment started, and when it ended.
public class MissionHistoryEntry {

    private final int missionId;
    private final String missionTitle;
    private final String assignedAt;
    private final String removedAt;
    private final boolean missionExists;

    public MissionHistoryEntry(int missionId, String missionTitle, String assignedAt,
                               String removedAt, boolean missionExists) {
        this.missionId = missionId;
        this.missionTitle = missionTitle;
        this.assignedAt = assignedAt;
        this.removedAt = removedAt;
        this.missionExists = missionExists;
    }

    public int getMissionId() {
        return missionId;
    }

    public String getMissionTitle() {
        return missionTitle;
    }

    // Date and time the agent was assigned, or null if the assignment was
    // made before history was kept
    public String getAssignedAt() {
        return assignedAt;
    }

    // Date and time the assignment ended, or null if it is still current
    public String getRemovedAt() {
        return removedAt;
    }

    // True while the agent is still assigned to the mission
    public boolean isCurrent() {
        return removedAt == null;
    }

    // False once the mission itself has been deleted
    public boolean missionExists() {
        return missionExists;
    }
}
