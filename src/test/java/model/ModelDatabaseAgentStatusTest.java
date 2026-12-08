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
}