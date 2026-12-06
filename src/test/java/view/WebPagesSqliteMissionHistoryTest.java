package view;

import controller.PageResult;
import model.AuditEntry;
import model.AuditLog;
import model.ModelDatabase;
import model.SqliteMissionStore;
import model.UserAccount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Integration test: WebPages sets up SqliteMissionHistory on a real database
// file and shows it on the agent's page (HW8 feature h).
class WebPagesSqliteMissionHistoryTest {

    @TempDir
    Path dir;

    private final UserAccount user = new UserAccount("Lina", "Hello123", false);

    private final AuditLog audit = new AuditLog() {
        @Override
        public void record(String username, String action, String item) {
        }

        @Override
        public List<AuditEntry> getEntries() {
            return List.of();
        }
    };

    @Test
    void agentPageShowsHistoryAndKeepsItAcrossRequests() throws Exception {
        Path file = dir.resolve("web.db");
        SqliteMissionStore store = new SqliteMissionStore(file);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();
            int facility = db.addFacility("Langley Station", "LGS");
            int ghost = db.addAgent("Ghost", null, null, null, facility);
            int skyfall = db.addMission("Skyfall", "Recover the drive", "2010-11-12", facility);
            WebPages pages = new WebPages(connection, store, audit);

            // First view sets history up. Nothing has been assigned yet.
            PageResult before = pages.handle("GET", "/agents/" + ghost, Map.of(), user);
            assertTrue(before.body().substring(before.body().indexOf("Mission history")).contains("None"));

            db.assignAgent(skyfall, ghost);
            db.unassignAgent(skyfall, ghost);

            PageResult after = pages.handle("GET", "/agents/" + ghost, Map.of(), user);
            String history = after.body().substring(after.body().indexOf("Mission history"));
            assertTrue(history.contains("Skyfall"));
            assertFalse(history.contains("Current"));
        }
    }

    @Test
    void assignmentsMadeBeforeTheFirstViewAreStillListed() throws Exception {
        Path file = dir.resolve("web.db");
        SqliteMissionStore store = new SqliteMissionStore(file);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + file)) {
            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();
            int facility = db.addFacility("Langley Station", "LGS");
            int ghost = db.addAgent("Ghost", null, null, null, facility);
            int skyfall = db.addMission("Skyfall", "Recover the drive", "2010-11-12", facility);
            db.assignAgent(skyfall, ghost);
            WebPages pages = new WebPages(connection, store, audit);

            PageResult page = pages.handle("GET", "/agents/" + ghost, Map.of(), user);

            String history = page.body().substring(page.body().indexOf("Mission history"));
            assertTrue(history.contains("Skyfall"));
            assertTrue(history.contains("Before history was kept"));
            assertTrue(history.contains("Current"));
        }
    }
}
