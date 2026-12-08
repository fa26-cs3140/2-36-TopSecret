package model;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class ModelDatabaseAgentStatusTest {

    @Test
    void newAgentDefaultsToActive() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            db.addAgent("Ghost", null, null, null, facility);

            Agent agent = db.getAgents().get(0);

            assertEquals(AgentStatus.ACTIVE, agent.getStatus());
            assertTrue(agent.isActive());
        }
    }

    @Test
    void savesAndRetrievesAllAgentStatuses() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            db.addAgent("Ghost", null, null, null,
                    facility, AgentStatus.ACTIVE);

            db.addAgent("Wraith", null, null, null,
                    facility, AgentStatus.INACTIVE);

            db.addAgent("Shadow", null, null, null,
                    facility, AgentStatus.DEAD);

            var agents = db.getAgents();

            assertEquals(3, agents.size());

            assertEquals(AgentStatus.ACTIVE,
                    agents.get(0).getStatus());

            assertEquals(AgentStatus.INACTIVE,
                    agents.get(1).getStatus());

            assertEquals(AgentStatus.DEAD,
                    agents.get(2).getStatus());
        }
    }

    @Test
    void rejectsNullAgentStatus() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            assertThrows(NullPointerException.class,
                    () -> db.addAgent("Ghost", null, null,
                            null, facility, null));

            assertTrue(db.getAgents().isEmpty());
        }
    }

    @Test
    void migratesExistingAgentsTable() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE facilities (" +
                        "id INTEGER PRIMARY KEY, " +
                        "name TEXT NOT NULL, " +
                        "abbreviation TEXT NOT NULL)");

                s.executeUpdate("CREATE TABLE agents (" +
                        "id INTEGER PRIMARY KEY, " +
                        "name TEXT NOT NULL, " +
                        "date_of_birth TEXT, " +
                        "date_of_death TEXT, " +
                        "notes TEXT, " +
                        "facility_id INTEGER NOT NULL)");

                s.executeUpdate("INSERT INTO facilities " +
                        "VALUES (1, 'Langley', 'HQ')");

                s.executeUpdate("INSERT INTO agents " +
                        "VALUES (1, 'Ghost', NULL, NULL, NULL, 1)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            Agent agent = db.getAgents().get(0);

            assertEquals(1, agent.getId());
            assertEquals("Ghost", agent.getName());
            assertEquals(AgentStatus.ACTIVE, agent.getStatus());

            // Running migration again should not cause errors.
            db.createTables();

            assertEquals(1, db.getAgents().size());
        }
    }

    @Test
    void databaseRejectsInvalidStatus() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent(
                    "Ghost", null, null, null, facility);

            try (Statement s = connection.createStatement()) {
                assertThrows(SQLException.class,
                        () -> s.executeUpdate(
                                "UPDATE agents SET status='INVALID' " +
                                        "WHERE id=" + agent));
            }

            assertEquals(AgentStatus.ACTIVE,
                    db.getAgents().get(0).getStatus());
        }
    }
    @Test
    void activeAgentCanBeAssigned() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent("Ghost", null, null,
                    null, facility, AgentStatus.ACTIVE);

            int mission = db.addMission(
                    "Test Mission", "Brief", "2026-12-07", facility);

            assertTrue(db.assignAgent(mission, agent));
            assertEquals(1, db.getAgentsForMission(mission).size());
            assertEquals(AgentStatus.ACTIVE,
                    db.getAgentsForMission(mission).get(0).getStatus());
        }
    }

    @Test
    void inactiveAgentCannotBeAssigned() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent("Ghost", null, null,
                    null, facility, AgentStatus.INACTIVE);

            int mission = db.addMission(
                    "Test Mission", "Brief", "2026-12-07", facility);

            assertThrows(IllegalArgumentException.class,
                    () -> db.assignAgent(mission, agent));

            assertTrue(db.getAgentsForMission(mission).isEmpty());
        }
    }

    @Test
    void deadAgentCannotBeAssigned() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent("Ghost", null, null,
                    null, facility, AgentStatus.DEAD);

            int mission = db.addMission(
                    "Test Mission", "Brief", "2026-12-07", facility);

            assertThrows(IllegalArgumentException.class,
                    () -> db.assignAgent(mission, agent));

            assertTrue(db.getAgentsForMission(mission).isEmpty());
        }
    }
    @Test
    void groupAssignmentRejectsInactiveAgent() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");

                s.executeUpdate("INSERT INTO missions VALUES " +
                        "(1, 'Test Mission', 'Brief', '2026-12-07')");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int active = db.addAgent("Ghost", null, null,
                    null, facility, AgentStatus.ACTIVE);

            int inactive = db.addAgent("Wraith", null, null,
                    null, facility, AgentStatus.INACTIVE);

            assertThrows(IllegalArgumentException.class,
                    () -> db.assignMission(1, facility,
                            java.util.List.of(active, inactive)));

            assertTrue(db.getAgentsForMission(1).isEmpty());
        }
    }

    @Test
    void groupAssignmentRejectsDeadAgent() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");

                s.executeUpdate("INSERT INTO missions VALUES " +
                        "(1, 'Test Mission', 'Brief', '2026-12-07')");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int active = db.addAgent("Ghost", null, null,
                    null, facility, AgentStatus.ACTIVE);

            int dead = db.addAgent("Shadow", null, null,
                    null, facility, AgentStatus.DEAD);

            assertThrows(IllegalArgumentException.class,
                    () -> db.assignMission(1, facility,
                            java.util.List.of(active, dead)));

            assertTrue(db.getAgentsForMission(1).isEmpty());
        }
    }
    @Test
    void inactiveStatusRemovesCurrentAssignments() throws Exception {
        verifyAssignmentRemoval(AgentStatus.INACTIVE);
    }

    @Test
    void deadStatusRemovesCurrentAssignments() throws Exception {
        verifyAssignmentRemoval(AgentStatus.DEAD);
    }

    private void verifyAssignmentRemoval(AgentStatus status)
            throws Exception {

        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent("Ghost", null, null,
                    null, facility);

            int otherAgent = db.addAgent("Wraith", null, null,
                    null, facility);

            int mission1 = db.addMission(
                    "Mission One", "Brief", "2026-12-07", facility);

            int mission2 = db.addMission(
                    "Mission Two", "Brief", "2026-12-07", facility);

            db.assignAgent(mission1, agent);
            db.assignAgent(mission2, agent);
            db.assignAgent(mission1, otherAgent);

            assertTrue(db.updateAgentStatus(agent, status));

            assertEquals(status, db.getAgents().get(0).getStatus());

            assertTrue(db.getMissionsForAgent(agent).isEmpty());

            assertTrue(db.getAgentsForMission(mission2).isEmpty());

            assertEquals(1, db.getAgentsForMission(mission1).size());

            assertEquals(otherAgent,
                    db.getAgentsForMission(mission1).get(0).getId());

            assertThrows(IllegalArgumentException.class,
                    () -> db.assignAgent(mission1, agent));
        }
    }

    @Test
    void reactivatedAgentCanReceiveAssignments() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent("Ghost", null, null,
                    null, facility);

            int mission = db.addMission(
                    "Test Mission", "Brief", "2026-12-07", facility);

            db.assignAgent(mission, agent);

            assertTrue(db.updateAgentStatus(
                    agent, AgentStatus.INACTIVE));

            assertTrue(db.updateAgentStatus(
                    agent, AgentStatus.ACTIVE));

            assertTrue(db.getMissionsForAgent(agent).isEmpty());

            assertTrue(db.assignAgent(mission, agent));

            assertEquals(1, db.getMissionsForAgent(agent).size());
        }
    }

    @Test
    void updatingActiveStatusPreservesAssignments() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent("Ghost", null, null,
                    null, facility);

            int mission = db.addMission(
                    "Test Mission", "Brief", "2026-12-07", facility);

            db.assignAgent(mission, agent);

            assertTrue(db.updateAgentStatus(
                    agent, AgentStatus.ACTIVE));

            assertEquals(1, db.getMissionsForAgent(agent).size());
        }
    }

    @Test
    void statusUpdateRejectsMissingAgentAndNullStatus() throws Exception {
        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            assertFalse(db.updateAgentStatus(
                    999, AgentStatus.INACTIVE));

            assertThrows(NullPointerException.class,
                    () -> db.updateAgentStatus(999, null));
        }
    }
    @Test
    void statusUpdateRollsBackWhenAssignmentRemovalFails()
            throws Exception {
        verifyAgentUpdateRollback(false);
    }

    @Test
    void fullAgentUpdateRollsBackWhenAssignmentRemovalFails()
            throws Exception {
        verifyAgentUpdateRollback(true);
    }

    private void verifyAgentUpdateRollback(boolean fullUpdate)
            throws Exception {

        try (Connection connection =
                     DriverManager.getConnection("jdbc:sqlite::memory:")) {

            try (Statement s = connection.createStatement()) {
                s.executeUpdate("CREATE TABLE missions (" +
                        "id INTEGER PRIMARY KEY, title TEXT, " +
                        "brief TEXT, date TEXT)");
            }

            ModelDatabase db = new ModelDatabase(connection);
            db.createTables();

            int facility = db.addFacility("Langley", "HQ");

            int agent = db.addAgent("Ghost", null, null,
                    "Original notes", facility);

            int mission = db.addMission(
                    "Test Mission", "Brief", "2026-12-07", facility);

            db.assignAgent(mission, agent);

            // Force assignment removal to fail.
            try (Statement s = connection.createStatement()) {
                s.executeUpdate(
                        "CREATE TRIGGER prevent_assignment_removal " +
                                "BEFORE DELETE ON mission_agents " +
                                "BEGIN " +
                                "SELECT RAISE(ABORT, 'Forced deletion failure'); " +
                                "END");
            }

            if (fullUpdate) {
                assertThrows(SQLException.class,
                        () -> db.updateAgent(
                                agent, "Changed Name", null, null,
                                "Changed notes", facility,
                                AgentStatus.INACTIVE));
            } else {
                assertThrows(SQLException.class,
                        () -> db.updateAgentStatus(
                                agent, AgentStatus.INACTIVE));
            }

            Agent unchanged = db.getAgents().get(0);

            assertEquals("Ghost", unchanged.getName());
            assertEquals("Original notes", unchanged.getNotes());
            assertEquals(AgentStatus.ACTIVE, unchanged.getStatus());

            assertEquals(1, db.getMissionsForAgent(agent).size());
            assertEquals(1, db.getAgentsForMission(mission).size());

            assertTrue(connection.getAutoCommit());
        }
    }
}