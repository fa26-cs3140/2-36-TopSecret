package model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SqliteAuditLogTest {

    @TempDir
    Path dir;

    private final Clock fixed = Clock.fixed(Instant.parse("2026-10-22T13:45:30.250Z"), ZoneOffset.UTC);

    @Test
    void newLogIsEmpty() {
        assertTrue(new SqliteAuditLog(dir.resolve("test.db"), fixed).getEntries().isEmpty());
    }

    @Test
    void recordSavesWhoWhatItemAndWhen() {
        AuditLog log = new SqliteAuditLog(dir.resolve("test.db"), fixed);
        log.record("smayan", AuditLog.READ, "Brief #3: Project Bluebird");
        AuditEntry e = log.getEntries().get(0);
        assertEquals(1, e.getId());
        assertEquals("2026-10-22T13:45:30", e.getTimestamp());
        assertEquals("smayan", e.getUsername());
        assertEquals("READ", e.getAction());
        assertEquals("Brief #3: Project Bluebird", e.getItem());
    }

    @Test
    void entriesComeBackOldestFirstAndSurviveRestart() {
        Path db = dir.resolve("test.db");
        new SqliteAuditLog(db, fixed).record("agent", AuditLog.CREATE, "Agent: Ghost");
        new SqliteAuditLog(db, fixed).record("bob", AuditLog.READ, "Agent: Ghost");
        List<AuditEntry> entries = new SqliteAuditLog(db).getEntries();
        assertEquals(2, entries.size());
        assertEquals("CREATE", entries.get(0).getAction());
        assertEquals("bob", entries.get(1).getUsername());
    }

    @Test
    void defaultClockRecordsCurrentTime() {
        AuditLog log = new SqliteAuditLog(dir.resolve("test.db"));
        log.record("agent", AuditLog.READ, "Facility: Rose Garden");
        assertFalse(log.getEntries().get(0).getTimestamp().isBlank());
    }

    @Test
    void blankFieldsAreRejected() {
        AuditLog log = new SqliteAuditLog(dir.resolve("test.db"), fixed);
        assertThrows(IllegalArgumentException.class, () -> log.record(" ", "READ", "x"));
        assertThrows(IllegalArgumentException.class, () -> log.record("agent", null, "x"));
        assertThrows(IllegalArgumentException.class, () -> log.record("agent", "READ", ""));
        assertTrue(log.getEntries().isEmpty());
    }

    @Test
    void createsMissingFolder() {
        new SqliteAuditLog(dir.resolve("new/folder/test.db"), fixed);
        assertTrue(Files.exists(dir.resolve("new/folder/test.db")));
    }

    @Test
    void badDatabasePathThrowsIllegalStateException() throws Exception {
        Files.createDirectory(dir.resolve("taken.db"));
        assertThrows(IllegalStateException.class, () -> new SqliteAuditLog(dir.resolve("taken.db"), fixed));
    }

    // HW8 feature e: three events recorded out of date order, by two users
    private AuditLog threeEvents(Path db) {
        new SqliteAuditLog(db, at("2026-12-02T12:00:00Z")).record("bob", AuditLog.READ, "Brief #1");
        new SqliteAuditLog(db, at("2026-12-02T09:00:00Z")).record("lina", AuditLog.CREATE, "Agent: Ghost");
        new SqliteAuditLog(db, at("2026-12-02T15:00:00Z")).record("bob", AuditLog.DELETE, "Brief #1");
        return new SqliteAuditLog(db);
    }

    private static Clock at(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    private static List<String> times(List<AuditEntry> entries) {
        return entries.stream().map(e -> e.getTimestamp().substring(11, 13)).toList();
    }

    @Test
    void sortsByDateOldestOrNewestFirst() {
        AuditLog log = threeEvents(dir.resolve("test.db"));
        assertEquals(List.of("09", "12", "15"), times(log.getEntries(null, false)));
        assertEquals(List.of("15", "12", "09"), times(log.getEntries(null, true)));
        assertEquals(3, log.getEntries(" ", false).size());
    }

    @Test
    void filtersByOneUser() {
        AuditLog log = threeEvents(dir.resolve("test.db"));
        List<AuditEntry> bob = log.getEntries("bob", true);
        assertEquals(List.of("15", "12"), times(bob));
        assertTrue(bob.stream().allMatch(e -> e.getUsername().equals("bob")));
        assertEquals("CREATE", log.getEntries("lina", false).get(0).getAction());
        assertTrue(log.getEntries("nobody", false).isEmpty());
    }

    @Test
    void sqlInjectionInTheUserFilterMatchesNothing() {
        AuditLog log = threeEvents(dir.resolve("test.db"));
        assertTrue(log.getEntries("' OR '1'='1", false).isEmpty());
        assertTrue(log.getEntries("bob'; DROP TABLE audit_log; --", false).isEmpty());
        assertEquals(3, log.getEntries().size());
    }

    @Test
    void usernamesAreListedOnceInOrder() {
        AuditLog log = threeEvents(dir.resolve("test.db"));
        assertEquals(List.of("bob", "lina"), log.getUsernames());
        assertTrue(new SqliteAuditLog(dir.resolve("empty.db")).getUsernames().isEmpty());
    }

    @Test
    void filterAndUsernamesReportAMissingTable() throws Exception {
        Path db = dir.resolve("test.db");
        AuditLog log = new SqliteAuditLog(db, fixed);
        try (var c = java.sql.DriverManager.getConnection("jdbc:sqlite:" + db);
             var st = c.createStatement()) {
            st.execute("DROP TABLE audit_log");
        }
        assertThrows(IllegalStateException.class, () -> log.getEntries("bob", false));
        assertThrows(IllegalStateException.class, log::getUsernames);
    }
}
