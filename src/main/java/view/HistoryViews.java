package view;

import model.MissionHistoryEntry;

import java.util.List;

// Shows an agent's mission history (HW8 feature h): as an HTML table for the
// web view and as plain lines for the terminal.
// Stub: implemented in a later commit.
public class HistoryViews {

    // Web: a heading and one table row per assignment, oldest first
    public String html(List<MissionHistoryEntry> history) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // Terminal: a heading and one line per assignment, oldest first
    public String text(List<MissionHistoryEntry> history) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
