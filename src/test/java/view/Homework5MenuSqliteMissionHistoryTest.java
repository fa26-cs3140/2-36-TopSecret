package view;

import model.AuditEntry;
import model.AuditLog;
import model.ModelDatabase;
import model.SqliteMissionHistory;
import model.UserAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

// Integration test: reading an agent in the terminal (Homework5Menu) shows the
// mission history kept by SqliteMissionHistory (HW8 feature h).
class Homework5MenuSqliteMissionHistoryTest {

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

    private Connection connection;
    private ModelDatabase db;
    private int ghost;
    private int skyfall;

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
        skyfall = db.addMission("Skyfall", "Recover the drive", "2010-11-12", facility);
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    // Main menu 2 (Agents), 2 (Read an entry), the agent id, then back out
    private String readAgent(boolean withHistory) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Homework5Menu menu = new Homework5Menu(db, new Scanner("2\n2\n" + ghost + "\n0\n0\n"),
                new PrintStream(output, true), audit, null, user, false);
        if (withHistory) {
            menu.setMissionHistory(new SqliteMissionHistory(connection));
        }
        menu.run();
        return output.toString();
    }

    @Test
    void readingAnAgentShowsCurrentAndPastMissions() throws Exception {
        new SqliteMissionHistory(connection);
        db.assignAgent(skyfall, ghost);
        db.unassignAgent(skyfall, ghost);
        db.assignAgent(skyfall, ghost);

        String out = readAgent(true);

        assertTrue(out.contains("Name: Ghost"), out);
        assertTrue(out.contains("Mission history:"), out);
        assertTrue(out.contains("Skyfall (mission #" + skyfall + "): assigned"), out);
        assertTrue(out.contains(", ended "), out);
        assertTrue(out.contains(", current"), out);
    }

    @Test
    void agentWithNoAssignmentsShowsNone() {
        assertTrue(readAgent(true).contains("Mission history: none"));
    }

    @Test
    void menuWithoutHistorySetStillReadsTheAgent() throws Exception {
        db.assignAgent(skyfall, ghost);

        String out = readAgent(false);

        assertTrue(out.contains("Name: Ghost"), out);
        assertTrue(out.contains("Mission history: none"), out);
    }
}
