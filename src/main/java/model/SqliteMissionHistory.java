package model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// Mission history kept in the SQLite database (HW8 feature h).
// The database itself records every assignment and removal with triggers on
// mission_agents, so history is kept no matter which part of the program
// changes an assignment.
public class SqliteMissionHistory implements MissionHistory {

    private final Connection connection;

    // Sets up history keeping on this database. Safe to call more than once.
    public SqliteMissionHistory(Connection connection) {
        this.connection = connection;
        try (Statement s = connection.createStatement()) {
            // No foreign key on mission_id: the entry stays after the mission is deleted
            s.executeUpdate("CREATE TABLE IF NOT EXISTS agent_mission_history ("
                    + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "agent_id INTEGER NOT NULL REFERENCES agents(id) ON DELETE CASCADE, "
                    + "mission_id INTEGER NOT NULL, "
                    + "mission_title TEXT NOT NULL, "
                    + "assigned_at TEXT, "
                    + "removed_at TEXT)");

            // An agent is assigned: start a history entry
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS history_agent_assigned "
                    + "AFTER INSERT ON mission_agents BEGIN "
                    + "INSERT INTO agent_mission_history"
                    + "(agent_id, mission_id, mission_title, assigned_at) "
                    + "VALUES (NEW.agent_id, NEW.mission_id, "
                    + "COALESCE((SELECT title FROM missions WHERE id = NEW.mission_id), ''), "
                    + "datetime('now', 'localtime')); END");

            // An agent is removed (or the mission is deleted): end the open entry
            s.executeUpdate("CREATE TRIGGER IF NOT EXISTS history_agent_removed "
                    + "AFTER DELETE ON mission_agents BEGIN "
                    + "UPDATE agent_mission_history "
                    + "SET removed_at = datetime('now', 'localtime') "
                    + "WHERE agent_id = OLD.agent_id AND mission_id = OLD.mission_id "
                    + "AND removed_at IS NULL; END");

            // Assignments made before history was kept: add them once, with no start time
            s.executeUpdate("INSERT INTO agent_mission_history(agent_id, mission_id, mission_title) "
                    + "SELECT ma.agent_id, ma.mission_id, COALESCE(m.title, '') "
                    + "FROM mission_agents ma LEFT JOIN missions m ON m.id = ma.mission_id "
                    + "WHERE NOT EXISTS (SELECT 1 FROM agent_mission_history h "
                    + "WHERE h.agent_id = ma.agent_id AND h.mission_id = ma.mission_id "
                    + "AND h.removed_at IS NULL)");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot set up mission history", e);
        }
    }

    @Override
    public List<MissionHistoryEntry> getHistoryForAgent(int agentId) {
        List<MissionHistoryEntry> history = new ArrayList<>();
        // Shows the mission's current title while the mission still exists
        String sql = "SELECT h.mission_id, COALESCE(m.title, h.mission_title) AS title, "
                + "h.assigned_at, h.removed_at, m.id IS NOT NULL AS mission_exists "
                + "FROM agent_mission_history h LEFT JOIN missions m ON m.id = h.mission_id "
                + "WHERE h.agent_id = ? ORDER BY h.id";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, agentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    history.add(new MissionHistoryEntry(rs.getInt("mission_id"),
                            rs.getString("title"), rs.getString("assigned_at"),
                            rs.getString("removed_at"), rs.getBoolean("mission_exists")));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot read mission history", e);
        }
        return history;
    }
}
