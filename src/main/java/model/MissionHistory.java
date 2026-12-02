package model;

import java.util.List;

// An agent's mission history (HW8 feature h): every mission the agent has been
// assigned to, including assignments that have ended.
public interface MissionHistory {

    // Oldest assignment first. Empty if the agent has never been assigned.
    List<MissionHistoryEntry> getHistoryForAgent(int agentId);
}
