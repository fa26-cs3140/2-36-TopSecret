package model;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Tests for an agent's mission history (HW8 feature h), with a real in-memory database.
// Disabled until SqliteMissionHistory is implemented.
@Disabled("SqliteMissionHistory is not implemented yet")
class SqliteMissionHistoryTest {

    private static final String TIMESTAMP = "\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}";

    private Connection connection;
    private ModelDatabase db;
    private MissionHistory history;
    private int facility;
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
        facility = db.addFacility("Langley Station", "LGS");
        ghost = db.addAgent("Ghost", null, null, null, facility);
        echo = db.addAgent("Echo", null, null, null, facility);
        skyfall = db.addMission("Skyfall", "Recover the drive", "2010-11-12", facility);
        blackSky = db.addMission("Black Sky", "Watch the harbor", "2005-09-12", facility);
        history = new SqliteMissionHistory(connection);
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    @Test
    void agentWhoWasNeverAssignedHasNoHistory() {
        assertTrue(history.getHistoryForAgent(ghost).isEmpty());
        assertTrue(history.getHistoryForAgent(999).isEmpty());
    }

    @Test
    void assigningAnAgentStartsACurrentEntry() throws Exception {
        db.assignAgent(skyfall, ghost);

        List<MissionHistoryEntry> entries = history.getHistoryForAgent(ghost);

        assertEquals(1, entries.size());
        MissionHistoryEntry entry = entries.get(0);
        assertEquals(skyfall, entry.getMissionId());
        assertEquals("Skyfall", entry.getMissionTitle());
        assertTrue(entry.getAssignedAt().matches(TIMESTAMP), entry.getAssignedAt());
        assertNull(entry.getRemovedAt());
        assertTrue(entry.isCurrent());
        assertTrue(entry.missionExists());
    }

    @Test
    void removingAnAgentKeepsTheEntryAndEndsIt() throws Exception {
        db.assignAgent(skyfall, ghost);

        db.unassignAgent(skyfall, ghost);

        List<MissionHistoryEntry> entries = history.getHistoryForAgent(ghost);
        assertEquals(1, entries.size());
        assertFalse(entries.get(0).isCurrent());
        assertTrue(entries.get(0).getRemovedAt().matches(TIMESTAMP));
        assertEquals("Skyfall", entries.get(0).getMissionTitle());
    }

    @Test
    void assigningAgainAfterRemovalAddsASecondEntry() throws Exception {
        db.assignAgent(skyfall, ghost);
        db.unassignAgent(skyfall, ghost);
        db.assignAgent(skyfall, ghost);

        List<MissionHistoryEntry> entries = history.getHistoryForAgent(ghost);

        assertEquals(2, entries.size());
        assertFalse(entries.get(0).isCurrent());
        assertTrue(entries.get(1).isCurrent());
    }

    @Test
    void historyListsMissionsOldestFirst() throws Exception {
        db.assignAgent(blackSky, ghost);
        db.assignAgent(skyfall, ghost);

        List<MissionHistoryEntry> entries = history.getHistoryForAgent(ghost);

        assertEquals("Black Sky", entries.get(0).getMissionTitle());
        assertEquals("Skyfall", entries.get(1).getMissionTitle());
    }

    @Test
    void eachAgentHasTheirOwnHistory() throws Exception {
        db.assignAgent(skyfall, ghost);
        db.assignAgent(blackSky, echo);

        assertEquals("Skyfall", history.getHistoryForAgent(ghost).get(0).getMissionTitle());
        assertEquals("Black Sky", history.getHistoryForAgent(echo).get(0).getMissionTitle());
        assertEquals(1, history.getHistoryForAgent(echo).size());
    }

    @Test
    void removingOneAgentDoesNotEndAnotherAgentsEntry() throws Exception {
        db.assignAgent(skyfall, ghost);
        db.assignAgent(skyfall, echo);

        db.unassignAgent(skyfall, ghost);

        assertFalse(history.getHistoryForAgent(ghost).get(0).isCurrent());
        assertTrue(history.getHistoryForAgent(echo).get(0).isCurrent());
    }

    @Test
    void agentsGivenWhenAMissionIsCreatedAreRecorded() throws Exception {
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("INSERT INTO missions VALUES (50, 'Joint Op', 'Both', '2026-01-01')");
        }

        db.assignMission(50, facility, List.of(ghost, echo));

        assertEquals("Joint Op", history.getHistoryForAgent(ghost).get(0).getMissionTitle());
        assertEquals("Joint Op", history.getHistoryForAgent(echo).get(0).getMissionTitle());
    }

    @Test
    void renamedMissionShowsItsNewTitle() throws Exception {
        db.assignAgent(skyfall, ghost);

        db.updateMission(skyfall, "Skyfall II", "New plan", "2011-01-01", facility);

        assertEquals("Skyfall II", history.getHistoryForAgent(ghost).get(0).getMissionTitle());
    }

    @Test
    void deletedMissionStaysInHistoryAsEnded() throws Exception {
        db.assignAgent(skyfall, ghost);

        try (Statement s = connection.createStatement()) {
            s.executeUpdate("DELETE FROM missions WHERE id = " + skyfall);
        }

        MissionHistoryEntry entry = history.getHistoryForAgent(ghost).get(0);
        assertEquals("Skyfall", entry.getMissionTitle());
        assertFalse(entry.isCurrent());
        assertFalse(entry.missionExists());
    }

    @Test
    void assignmentsMadeBeforeHistoryWasKeptAreAddedOnce() throws Exception {
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("DROP TRIGGER history_agent_assigned");
            s.executeUpdate("INSERT INTO mission_agents VALUES (" + skyfall + ", " + echo + ")");
        }

        new SqliteMissionHistory(connection);
        new SqliteMissionHistory(connection);

        List<MissionHistoryEntry> entries = history.getHistoryForAgent(echo);
        assertEquals(1, entries.size());
        assertEquals("Skyfall", entries.get(0).getMissionTitle());
        assertNull(entries.get(0).getAssignedAt());
        assertTrue(entries.get(0).isCurrent());
    }

    @Test
    void settingUpHistoryTwiceDoesNotRecordTwice() throws Exception {
        new SqliteMissionHistory(connection);

        db.assignAgent(skyfall, ghost);

        assertEquals(1, history.getHistoryForAgent(ghost).size());
    }

    @Test
    void deletingAnAgentRemovesTheirHistory() throws Exception {
        db.assignAgent(skyfall, ghost);
        db.unassignAgent(skyfall, ghost);

        db.deleteAgent(ghost);

        assertTrue(history.getHistoryForAgent(ghost).isEmpty());
    }
}
