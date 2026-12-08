package view;

import model.AuditEntry;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// HW8 feature e: the audit log table and its filter and sort form
@Disabled("Feature e: form not written yet")
class AuditViewsTest {

    private final AuditViews views = new AuditViews();
    private final List<AuditEntry> entries = List.of(
            new AuditEntry(1, "2026-12-01T09:00:00", "lina", "READ", "Brief <b>1</b>"));

    @Test
    void formFiltersByUserAndSortsByDateWithoutJavaScript() {
        String html = views.html(entries, List.of("bob", "lina"), "", false);
        assertTrue(html.contains("<form method=\"get\" action=\"/audit\">"));
        assertTrue(html.contains("<select id=\"user\" name=\"user\">"));
        assertTrue(html.contains("<option value=\"\" selected>All users</option>"));
        assertTrue(html.contains("<option value=\"bob\">bob</option>"));
        assertTrue(html.contains("<option value=\"asc\" selected>Oldest first</option>"));
        assertTrue(html.contains("<option value=\"desc\">Newest first</option>"));
        assertFalse(html.contains("<script"));
    }

    @Test
    void currentChoicesStaySelected() {
        String html = views.html(entries, List.of("bob", "lina"), "lina", true);
        assertTrue(html.contains("<option value=\"lina\" selected>lina</option>"));
        assertTrue(html.contains("<option value=\"\">All users</option>"));
        assertTrue(html.contains("<option value=\"desc\" selected>Newest first</option>"));
        assertTrue(html.contains("<option value=\"asc\">Oldest first</option>"));
        assertTrue(views.html(entries, List.of("bob"), null, false)
                .contains("<option value=\"\" selected>All users</option>"));
    }

    @Test
    void entriesAreShownAsEscapedRows() {
        String html = views.html(entries, List.of("lina"), "", false);
        assertTrue(html.contains("<th>Date</th><th>User</th><th>Action</th><th>Item</th>"));
        assertTrue(html.contains("<td>2026-12-01T09:00:00</td><td>lina</td><td>READ</td>"));
        assertTrue(html.contains("Brief &lt;b&gt;1&lt;/b&gt;"));
    }

    @Test
    void namesAreEscapedInTheForm() {
        String html = views.html(List.of(), List.of("a\"><script>"), "", false);
        assertTrue(html.contains("value=\"a&quot;&gt;&lt;script&gt;\""));
        assertFalse(html.contains("<script>"));
    }

    @Test
    void noMatchesSaysSo() {
        String html = views.html(List.of(), List.of(), "ghost", false);
        assertTrue(html.contains("No audit entries match."));
        assertFalse(html.contains("<table>"));
    }
}
