package model;

import java.sql.Connection;
import java.util.List;

// Mission history kept in the SQLite database (HW8 feature h).
// The database itself records every assignment and removal, so history is
// kept no matter which part of the program changes an assignment.
// Stub: implemented in a later commit.
public class SqliteMissionHistory implements MissionHistory {

    // Sets up history keeping on this database. Safe to call more than once.
    public SqliteMissionHistory(Connection connection) {
    }

    @Override
    public List<MissionHistoryEntry> getHistoryForAgent(int agentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
