package view;

import controller.PageResult;
import model.AuditLog;
import model.FilePortraitStore;
import model.ModelDatabase;
import model.SqliteAuditLog;
import model.SqliteMissionStore;
import model.UserAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Integration test: the web audit log page filters and sorts a real SQLite
// audit log (HW8 feature e)
class WebPagesSqliteAuditLogTest {

    @TempDir
    Path dir;

    private Connection connection;
    private WebPages pages;
    private final UserAccount admin = new UserAccount("Admin", "Hello123", true);

    @BeforeEach
    void setUp() throws Exception {
        Path file = dir.resolve("web.db");
        connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        new ModelDatabase(connection).createTables();
        // Recorded out of date order: lina at 9:00, bob at 12:00 and 15:00
        new SqliteAuditLog(file, at("2026-12-02T12:00:00Z")).record("bob", AuditLog.READ, "Brief #1");
        new SqliteAuditLog(file, at("2026-12-02T09:00:00Z")).record("lina", AuditLog.CREATE, "Agent: Ghost");
        new SqliteAuditLog(file, at("2026-12-02T15:00:00Z")).record("bob", AuditLog.DELETE, "Brief #2");
        // The admin's own view is recorded at a later time
        pages = new WebPages(connection, new SqliteMissionStore(file),
                new SqliteAuditLog(file, at("2026-12-03T08:00:00Z")), null,
                new FilePortraitStore(dir.resolve("portraits")));
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    private static Clock at(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    private String audit(Map<String, String> params) throws Exception {
        PageResult result = pages.handle("GET", "/audit", params, admin);
        assertEquals(200, result.status());
        return result.body();
    }

    @Test
    void defaultIsEveryoneOldestFirst() throws Exception {
        String html = audit(Map.of());
        assertTrue(html.indexOf("Agent: Ghost") < html.indexOf("Brief #1"));
        assertTrue(html.indexOf("Brief #1") < html.indexOf("Brief #2"));
        assertTrue(html.contains("Web audit log"));
    }

    @Test
    void newestFirstReversesTheDates() throws Exception {
        String html = audit(Map.of("sort", "desc"));
        assertTrue(html.indexOf("Web audit log") < html.indexOf("Brief #2"));
        assertTrue(html.indexOf("Brief #2") < html.indexOf("Brief #1"));
        assertTrue(html.indexOf("Brief #1") < html.indexOf("Agent: Ghost"));
    }

    @Test
    void filtersByOneUser() throws Exception {
        String html = audit(Map.of("user", "bob", "sort", "desc"));
        assertTrue(html.contains("Brief #1"));
        assertTrue(html.contains("Brief #2"));
        assertFalse(html.contains("Agent: Ghost"));
        assertTrue(html.contains("<option value=\"bob\" selected>bob</option>"));
    }

    @Test
    void sqlInjectionIsTreatedAsAName() throws Exception {
        String html = audit(Map.of("user", "' OR '1'='1", "sort", "asc; DROP TABLE audit_log"));
        assertTrue(html.contains("No audit entries match."));
        assertTrue(audit(Map.of()).contains("Agent: Ghost"));
    }

    @Test
    void standardUsersAreTurnedAway() throws Exception {
        PageResult result = pages.handle("GET", "/audit", Map.of(),
                new UserAccount("Lina", "Hello123", false));
        assertEquals(403, result.status());
    }

    @Test
    void theAuditListPageUsesTheSameView() throws Exception {
        String html = pages.render("/audit", admin);
        assertTrue(html.contains("<form method=\"get\" action=\"/audit\">"));
        assertTrue(html.indexOf("Agent: Ghost") < html.indexOf("Brief #1"));
    }
}
