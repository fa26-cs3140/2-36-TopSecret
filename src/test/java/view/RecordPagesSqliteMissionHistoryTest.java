package view;

import controller.PageResult;
import model.AuditEntry;
import model.AuditLog;
import model.ModelDatabase;
import model.SqliteMissionHistory;
import model.UserAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Integration test: the agent's web page (RecordPages) shows the mission
// history kept by SqliteMissionHistory in a real in-memory database (HW8 feature h).
class RecordPagesSqliteMissionHistoryTest {

    private final UserAccount user = new UserAccount("Lina", "Hello123", false);

    private Connection connection;
    private ModelDatabase db;
    private RecordPages pages;
    private int ghost;
    private int echo;
    private int skyfall;
    private int blackSky;

    @BeforeEach
    void setUp() throws Exception {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        db = new ModelDatabase(connection);
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("CREATE TABLE missions (id INTEGER PRIMARY KEY, title TEXT, "
                    + "brief TEXT, date TEXT)");
        }
        db.createTables();
        int facility = db.addFacility("Langley Station", "LGS");
        ghost = db.addAgent("Ghost", null, null, null, facility);
        echo = db.addAgent("Echo", null, null, null, facility);
        skyfall = db.addMission("Skyfall", "Recover the drive", "2010-11-12", facility);
        blackSky = db.addMission("Black Sky", "Watch the harbor", "2005-09-12", facility);
        pages = new RecordPages(db, new AuditLog() {
            @Override
            public void record(String username, String action, String item) {
            }

            @Override
            public List<AuditEntry> getEntries() {
                return List.of();
            }
        }, new SqliteMissionHistory(connection));
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    private String agentPage(int agentId) throws Exception {
        PageResult page = pages.handle("GET", "/agents/" + agentId, Map.of(), user);
        assertEquals(200, page.status());
        return page.body();
    }

    @Test
    void agentWithNoAssignmentsShowsAnEmptyHistory() throws Exception {
        String body = agentPage(ghost);

        assertTrue(body.contains("<h3>Mission history</h3>"));
        assertTrue(body.substring(body.indexOf("Mission history")).contains("None"));
    }

    @Test
    void currentAssignmentIsShownAsCurrentWithALink() throws Exception {
        db.assignAgent(skyfall, ghost);

        String history = agentPage(ghost);
        history = history.substring(history.indexOf("Mission history"));

        assertTrue(history.contains("<a href=\"/missions/" + skyfall + "\">Skyfall</a>"));
        assertTrue(history.contains("<td>Current</td>"));
    }

    @Test
    void pastAssignmentStaysInHistoryAfterTheAgentIsRemoved() throws Exception {
        db.assignAgent(skyfall, ghost);
        db.assignAgent(blackSky, ghost);
        db.unassignAgent(skyfall, ghost);

        String body = agentPage(ghost);
        String current = body.substring(body.indexOf("<h3>Missions</h3>"), body.indexOf("Mission history"));
        String history = body.substring(body.indexOf("Mission history"));

        // Skyfall is no longer a current mission, but it is still in the history
        assertFalse(current.contains("Skyfall"));
        assertTrue(current.contains("Black Sky"));
        assertTrue(history.contains("Skyfall"));
        assertTrue(history.contains("Black Sky"));
        assertTrue(history.indexOf("Skyfall") < history.indexOf("Black Sky"));
    }

    @Test
    void anotherAgentsHistoryIsNotShown() throws Exception {
        db.assignAgent(skyfall, echo);

        assertFalse(agentPage(ghost).contains("Skyfall"));
        assertTrue(agentPage(echo).contains("Skyfall"));
    }

    @Test
    void pagesBuiltWithoutHistoryStillShowTheAgent() throws Exception {
        RecordPages plain = new RecordPages(db, new AuditLog() {
            @Override
            public void record(String username, String action, String item) {
            }

            @Override
            public List<AuditEntry> getEntries() {
                return List.of();
            }
        });
        db.assignAgent(skyfall, ghost);

        PageResult page = plain.handle("GET", "/agents/" + ghost, Map.of(), user);

        assertEquals(200, page.status());
        assertTrue(page.body().contains("Ghost"));
        assertTrue(page.body().substring(page.body().indexOf("Mission history")).contains("None"));
    }
}
