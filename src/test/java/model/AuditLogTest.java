package model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// HW8 feature e: the default filter and sort, for logs that only have getEntries()
class AuditLogTest {

    private final AuditLog log = new AuditLog() {
        @Override
        public void record(String username, String action, String item) {
        }

        @Override
        public List<AuditEntry> getEntries() {
            return List.of(
                    new AuditEntry(1, "2026-12-01T09:00:00", "lina", "READ", "Brief #1"),
                    new AuditEntry(2, "2026-12-02T09:00:00", "bob", "CREATE", "Agent: Ghost"),
                    new AuditEntry(3, "2026-12-03T09:00:00", "lina", "DELETE", "Brief #1"));
        }
    };

    @Test
    void noUserMeansEveryoneOldestFirst() {
        List<AuditEntry> entries = log.getEntries(null, false);
        assertEquals(List.of(1, 2, 3), entries.stream().map(AuditEntry::getId).toList());
        assertEquals(3, log.getEntries("  ", false).size());
    }

    @Test
    void filtersByUserAndSortsNewestFirst() {
        List<AuditEntry> entries = log.getEntries("lina", true);
        assertEquals(List.of(3, 1), entries.stream().map(AuditEntry::getId).toList());
        assertTrue(log.getEntries("LINA", false).isEmpty());
    }

    @Test
    void usernamesAreListedOnceInOrder() {
        assertEquals(List.of("bob", "lina"), log.getUsernames());
    }
}
