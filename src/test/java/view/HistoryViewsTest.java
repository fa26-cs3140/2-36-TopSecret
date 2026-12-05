package view;

import model.MissionHistoryEntry;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Tests for showing an agent's mission history (HW8 feature h).
// Disabled until HistoryViews is implemented.
@Disabled("HistoryViews is not implemented yet")
class HistoryViewsTest {

    private final HistoryViews views = new HistoryViews();

    private final MissionHistoryEntry current =
            new MissionHistoryEntry(1, "Skyfall", "2026-12-01 09:00:00", null, true);
    private final MissionHistoryEntry ended =
            new MissionHistoryEntry(2, "Black Sky", "2026-11-01 08:00:00", "2026-11-20 17:30:00", true);
    private final MissionHistoryEntry deleted =
            new MissionHistoryEntry(3, "Old <Op>", "2026-10-01 08:00:00", "2026-10-05 12:00:00", false);
    private final MissionHistoryEntry beforeHistory =
            new MissionHistoryEntry(4, "Legacy", null, null, true);

    // ---------- Web ----------

    @Test
    void htmlSaysNoneForAnAgentWithNoHistory() {
        String html = views.html(List.of());

        assertTrue(html.contains("<h3>Mission history</h3>"));
        assertTrue(html.contains("None"));
        assertFalse(html.contains("<table>"));
    }

    @Test
    void htmlLinksEachMissionAndShowsItsDates() {
        String html = views.html(List.of(ended, current));

        assertTrue(html.contains("<th>Mission</th><th>Assigned</th><th>Ended</th>"));
        assertTrue(html.contains("<tr><td><a href=\"/missions/2\">Black Sky</a></td>"
                + "<td>2026-11-01 08:00:00</td><td>2026-11-20 17:30:00</td></tr>"));
        assertTrue(html.contains("<tr><td><a href=\"/missions/1\">Skyfall</a></td>"
                + "<td>2026-12-01 09:00:00</td><td>Current</td></tr>"));
    }

    @Test
    void htmlKeepsTheOrderItWasGiven() {
        String html = views.html(List.of(ended, current));

        assertTrue(html.indexOf("Black Sky") < html.indexOf("Skyfall"));
    }

    @Test
    void htmlShowsADeletedMissionWithoutALinkAndEscaped() {
        String html = views.html(List.of(deleted));

        assertTrue(html.contains("<td>Old &lt;Op&gt; (deleted)</td>"));
        assertFalse(html.contains("/missions/3"));
    }

    @Test
    void htmlExplainsAssignmentsFromBeforeHistoryWasKept() {
        String html = views.html(List.of(beforeHistory));

        assertTrue(html.contains("<td>Before history was kept</td><td>Current</td>"));
    }

    // ---------- Terminal ----------

    @Test
    void textSaysNoneForAnAgentWithNoHistory() {
        assertEquals("Mission history: none", views.text(List.of()));
    }

    @Test
    void textHasOneLinePerAssignment() {
        String[] lines = views.text(List.of(ended, current)).split("\\R");

        assertEquals(3, lines.length);
        assertEquals("Mission history:", lines[0]);
        assertEquals("  Black Sky (mission #2): assigned 2026-11-01 08:00:00, "
                + "ended 2026-11-20 17:30:00", lines[1]);
        assertEquals("  Skyfall (mission #1): assigned 2026-12-01 09:00:00, current", lines[2]);
    }

    @Test
    void textMarksDeletedMissionsAndEarlierAssignments() {
        String text = views.text(List.of(deleted, beforeHistory));

        assertTrue(text.contains("Old <Op> (mission #3, deleted): assigned 2026-10-01 08:00:00"));
        assertTrue(text.contains("Legacy (mission #4): assigned before history was kept, current"));
    }
}
