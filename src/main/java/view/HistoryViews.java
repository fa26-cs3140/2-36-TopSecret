package view;

import model.MissionHistoryEntry;

import java.util.List;

// Shows an agent's mission history (HW8 feature h): as an HTML table for the
// web view and as plain lines for the terminal.
public class HistoryViews {

    private static final String BEFORE_HISTORY = "Before history was kept";

    // Web: a heading and one table row per assignment, oldest first
    public String html(List<MissionHistoryEntry> history) {
        StringBuilder html = new StringBuilder("<h3>Mission history</h3>\n");
        if (history.isEmpty()) {
            return html.append("<p class=\"empty\">None</p>\n").toString();
        }
        html.append("<table>\n<thead><tr><th>Mission</th><th>Assigned</th>")
                .append("<th>Ended</th></tr></thead>\n<tbody>\n");
        for (MissionHistoryEntry entry : history) {
            html.append("<tr><td>").append(missionCell(entry)).append("</td><td>")
                    .append(WebLayout.escape(assigned(entry))).append("</td><td>")
                    .append(entry.isCurrent() ? "Current" : WebLayout.escape(entry.getRemovedAt()))
                    .append("</td></tr>\n");
        }
        return html.append("</tbody>\n</table>\n").toString();
    }

    // Terminal: a heading and one line per assignment, oldest first
    public String text(List<MissionHistoryEntry> history) {
        StringBuilder text = new StringBuilder("Mission history:");
        if (history.isEmpty()) {
            return text.append(" none").toString();
        }
        for (MissionHistoryEntry entry : history) {
            text.append(System.lineSeparator()).append("  ")
                    .append(entry.getMissionTitle())
                    .append(" (mission #").append(entry.getMissionId())
                    .append(entry.missionExists() ? "" : ", deleted").append("): assigned ")
                    .append(entry.getAssignedAt() == null
                            ? "before history was kept" : entry.getAssignedAt())
                    .append(entry.isCurrent() ? ", current" : ", ended " + entry.getRemovedAt());
        }
        return text.toString();
    }

    // The mission title, linked to the mission while it still exists
    private static String missionCell(MissionHistoryEntry entry) {
        String title = WebLayout.escape(entry.getMissionTitle());
        if (!entry.missionExists()) {
            return title + " (deleted)";
        }
        return "<a href=\"/missions/" + entry.getMissionId() + "\">" + title + "</a>";
    }

    private static String assigned(MissionHistoryEntry entry) {
        return entry.getAssignedAt() == null ? BEFORE_HISTORY : entry.getAssignedAt();
    }
}
