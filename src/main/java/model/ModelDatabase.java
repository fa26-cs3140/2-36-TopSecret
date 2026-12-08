package model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;

public class ModelDatabase {
    private final Connection connection;

    public ModelDatabase(Connection connection) throws SQLException {
        this.connection = Objects.requireNonNull(connection);
        if (!connection.getAutoCommit())
            throw new SQLException("Connection must use auto-commit");

        try (Statement s = connection.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }
    }

    public void createTables() throws SQLException {
        try (Statement s = connection.createStatement()) {
            // HW7: a facility is assigned to one country (NULL = none). A country may
            // have zero or more facilities.
            s.executeUpdate("CREATE TABLE IF NOT EXISTS countries (" +
                    "id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE COLLATE NOCASE)");

            s.executeUpdate("CREATE TABLE IF NOT EXISTS facilities (" +
                    "id INTEGER PRIMARY KEY, name TEXT NOT NULL, abbreviation TEXT NOT NULL, " +
                    "country_id INTEGER REFERENCES countries(id) ON DELETE RESTRICT)");

            // A database made before countries existed has no country_id column yet
            if (!hasColumn("facilities", "country_id")) {
                s.executeUpdate("ALTER TABLE facilities ADD COLUMN country_id " +
                        "INTEGER REFERENCES countries(id) ON DELETE RESTRICT");
            }
            s.executeUpdate("CREATE TABLE IF NOT EXISTS agents (" +
                    "id INTEGER PRIMARY KEY, name TEXT NOT NULL, " +
                    "date_of_birth TEXT, date_of_death TEXT, notes TEXT, " +
                    "facility_id INTEGER NOT NULL REFERENCES facilities(id) ON DELETE RESTRICT, " +
                    "status TEXT NOT NULL DEFAULT 'ACTIVE' " +
                    "CHECK(status IN ('ACTIVE', 'INACTIVE', 'DEAD')))");
            // HW8 Feature G: migrate existing databases to include agent status.
            if (!hasColumn("agents", "status")) {
                s.executeUpdate("ALTER TABLE agents ADD COLUMN status " +
                        "TEXT NOT NULL DEFAULT 'ACTIVE' " +
                        "CHECK(status IN ('ACTIVE', 'INACTIVE', 'DEAD'))");
            }

            s.executeUpdate("CREATE TABLE IF NOT EXISTS briefs (" +
                    "id INTEGER PRIMARY KEY, title TEXT NOT NULL, " +
                    "date TEXT NOT NULL, text TEXT NOT NULL)");

            s.executeUpdate("CREATE TABLE IF NOT EXISTS mission_facilities (" +
                    "mission_id INTEGER PRIMARY KEY REFERENCES missions(id) ON DELETE CASCADE, " +
                    "facility_id INTEGER NOT NULL REFERENCES facilities(id) ON DELETE RESTRICT)");

            s.executeUpdate("CREATE TABLE IF NOT EXISTS mission_agents (" +
                    "mission_id INTEGER NOT NULL REFERENCES missions(id) ON DELETE CASCADE, " +
                    "agent_id INTEGER NOT NULL REFERENCES agents(id) ON DELETE RESTRICT, " +
                    "PRIMARY KEY(mission_id, agent_id))");

            // A mission has zero or more briefs. UNIQUE(brief_id)
            // means a brief belongs to at most one mission. mission_id has no
            // foreign key on purpose: deleting a brief cascades into this table, and
            // that would fail wherever the missions table has not been created.
            // attachBrief checks that the mission exists before linking.
            s.executeUpdate("CREATE TABLE IF NOT EXISTS mission_briefs (" +
                    "mission_id INTEGER NOT NULL, " +
                    "brief_id INTEGER NOT NULL UNIQUE REFERENCES briefs(id) ON DELETE CASCADE, " +
                    "PRIMARY KEY(mission_id, brief_id))");
        }
    }

    // HW8 (features a and b): a missions table made before mission rules and status
    // existed, or made without SqliteMissionStore, gets the two columns added.
    // Does nothing if there is no missions table yet.
    private void ensureMissionColumns() throws SQLException {
        if (!exists("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", "missions"))
            return;
        try (Statement s = connection.createStatement()) {
            if (!hasColumn("missions", "rules"))
                s.executeUpdate("ALTER TABLE missions ADD COLUMN rules TEXT NOT NULL DEFAULT 'LONDON'");
            if (!hasColumn("missions", "status"))
                s.executeUpdate("ALTER TABLE missions ADD COLUMN status TEXT NOT NULL DEFAULT 'ACTIVE'");
        }
    }

    // True if the table already has a column with this name.
    // The table and column names are always fixed strings from this class.
    private boolean hasColumn(String table, String column) throws SQLException {
        try (Statement s = connection.createStatement();
             ResultSet r = s.executeQuery("PRAGMA table_info(" + table + ")")) {
            while (r.next())
                if (column.equalsIgnoreCase(r.getString("name")))
                    return true;
        }
        return false;
    }

    private int execute(String sql, Object... values) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++)
                p.setObject(i + 1, values[i]);
            return p.executeUpdate();
        }
    }

    private int getLastInsertId() throws SQLException {
        try (Statement s = connection.createStatement();
             ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
            if (r.next()) return r.getInt(1);
        }
        throw new SQLException("No ID returned");
    }

    public int addFacility(String name, String abbreviation) throws SQLException {
        execute("INSERT INTO facilities(name, abbreviation) VALUES (?,?)",
                name, abbreviation);
        return getLastInsertId();
    }

        public int addAgent(String name, String dob, String dod,
                String notes, int facilityId) throws SQLException {
            return addAgent(name, dob, dod, notes, facilityId,
                    AgentStatus.ACTIVE);
        }

        public int addAgent(String name, String dob, String dod,
                String notes, int facilityId,
        AgentStatus status) throws SQLException {

            Objects.requireNonNull(status);

            execute("INSERT INTO agents(name,date_of_birth,date_of_death,notes,facility_id,status) " +
                            "VALUES (?,?,?,?,?,?)",
                    name, dob, dod, notes, facilityId, status.name());

            return getLastInsertId();
        }

    public int addBrief(String title, String date, String text) throws SQLException {
        execute("INSERT INTO briefs(title,date,text) VALUES (?,?,?)",
                title, date, text);
        return getLastInsertId();
    }

    public List<Facility> getFacilities() throws SQLException {
        List<Facility> result = new ArrayList<>();

        try (Statement s = connection.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM facilities ORDER BY id")) {
            while (r.next())
                result.add(new Facility(r.getInt("id"),
                        r.getString("name"), r.getString("abbreviation"),
                        r.getInt("country_id"))); // NULL reads as 0 = no country
        }
        return result;
    }

    // ---------- Countries ----------

    // All countries ordered by id.
    public List<Country> getCountries() throws SQLException {
        List<Country> result = new ArrayList<>();

        try (Statement s = connection.createStatement();
             ResultSet r = s.executeQuery("SELECT id, name FROM countries ORDER BY id")) {
            while (r.next())
                result.add(new Country(r.getInt("id"), r.getString("name")));
        }
        return result;
    }

    // The country with this id, or null if there is none.
    public Country getCountry(int id) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT id, name FROM countries WHERE id=?")) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                if (r.next())
                    return new Country(r.getInt("id"), r.getString("name"));
            }
        }
        return null;
    }

    // The country this facility is assigned to, or null if it has none
    // (or there is no such facility).
    public Country getCountryForFacility(int facilityId) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT c.id, c.name FROM facilities f " +
                        "JOIN countries c ON c.id = f.country_id WHERE f.id=?")) {
            p.setInt(1, facilityId);
            try (ResultSet r = p.executeQuery()) {
                if (r.next())
                    return new Country(r.getInt("id"), r.getString("name"));
            }
        }
        return null;
    }

        public List<Agent> getAgents() throws SQLException {
            List<Agent> result = new ArrayList<>();

            try (Statement s = connection.createStatement();
                 ResultSet r = s.executeQuery("SELECT * FROM agents ORDER BY id")) {

                while (r.next())
                    result.add(new Agent(r.getInt("id"),
                            r.getString("name"),
                            r.getString("date_of_birth"),
                            r.getString("date_of_death"),
                            r.getString("notes"),
                            r.getInt("facility_id"),
                            AgentStatus.valueOf(r.getString("status"))));
            }

            return result;
        }

    public List<Brief> getBriefs() throws SQLException {
        List<Brief> result = new ArrayList<>();

        try (Statement s = connection.createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM briefs ORDER BY id")) {
            while (r.next())
                result.add(new Brief(r.getInt("id"), r.getString("title"),
                        r.getString("date"), r.getString("text")));
        }
        return result;
    }

    public void assignMission(int missionId, int facilityId,
                              List<Integer> agentIds) throws SQLException {
        if (agentIds == null || agentIds.isEmpty())
            throw new IllegalArgumentException("At least one agent required");

        for (Integer id : agentIds) {
            if (id == null) {
                throw new IllegalArgumentException("Agent ID cannot be null");
            }

            requireActiveAgent(id);
        }

        if (!connection.getAutoCommit())
            throw new SQLException("Connection must use auto-commit");

        connection.setAutoCommit(false);
        try {
            execute("INSERT INTO mission_facilities(mission_id,facility_id) VALUES (?,?)",
                    missionId, facilityId);

            for (int id : new LinkedHashSet<>(agentIds))
                execute("INSERT INTO mission_agents(mission_id,agent_id) VALUES (?,?)",
                        missionId, id);

            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    // ---------- Missions, joint operations and briefs ----------

    // Creates a mission run by one facility. It starts with no agents and no briefs.
    // Returns the new mission id.
    public int addMission(String title, String brief, String date,
                          int facilityId) throws SQLException {
        if (title == null || title.isBlank())
            throw new IllegalArgumentException("Mission title is required");
        requireExists("facilities", facilityId, "facility");

        if (!connection.getAutoCommit())
            throw new SQLException("Connection must use auto-commit");

        connection.setAutoCommit(false);
        try {
            execute("INSERT INTO missions(title,brief,date) VALUES (?,?,?)",
                    title.trim(), brief == null ? "" : brief, date);
            int missionId = getLastInsertId();
            execute("INSERT INTO mission_facilities(mission_id,facility_id) VALUES (?,?)",
                    missionId, facilityId);
            connection.commit();
            return missionId;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }
    private void requireActiveAgent(int agentId) throws SQLException {
        if (exists("SELECT 1 FROM agents WHERE id=? AND status<>?",
                agentId, AgentStatus.ACTIVE.name())) {
            throw new IllegalArgumentException(
                    "Inactive or dead agents cannot be assigned to missions.");
        }
    }

    // Assigns one agent to a mission. The agent may belong to any facility
    // (joint operation). Returns false if the agent was already assigned.
    // HW8: an inactive mission cannot have agents assigned (IllegalStateException).
    public boolean assignAgent(int missionId, int agentId) throws SQLException {
        requireExists("missions", missionId, "mission");
        requireExists("agents", agentId, "agent");
        if (!isMissionActive(missionId))
            throw new IllegalStateException(
                    "Mission #" + missionId + " is inactive: agents cannot be assigned");
        requireActiveAgent(agentId);
        if (exists("SELECT 1 FROM mission_agents WHERE mission_id=? AND agent_id=?",
                missionId, agentId))
            return false;
        execute("INSERT INTO mission_agents(mission_id,agent_id) VALUES (?,?)",
                missionId, agentId);
        return true;
    }

    // Returns false if the agent was not assigned to the mission.
    public boolean unassignAgent(int missionId, int agentId) throws SQLException {
        return execute("DELETE FROM mission_agents WHERE mission_id=? AND agent_id=?",
                missionId, agentId) > 0;
    }

    // Attaches a brief to a mission. A brief belongs to at most one mission.
    // Returns false if it was already attached to this mission, and throws
    // IllegalArgumentException if it belongs to a different one.
    public boolean attachBrief(int missionId, int briefId) throws SQLException {
        requireExists("missions", missionId, "mission");
        requireExists("briefs", briefId, "brief");

        try (PreparedStatement p = connection.prepareStatement(
                "SELECT mission_id FROM mission_briefs WHERE brief_id=?")) {
            p.setInt(1, briefId);
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    int owner = r.getInt(1);
                    if (owner == missionId)
                        return false;
                    throw new IllegalArgumentException(
                            "Brief #" + briefId + " already belongs to mission #" + owner);
                }
            }
        }
        execute("INSERT INTO mission_briefs(mission_id,brief_id) VALUES (?,?)",
                missionId, briefId);
        return true;
    }

    // Returns false if the brief was not attached to the mission.
    public boolean detachBrief(int missionId, int briefId) throws SQLException {
        return execute("DELETE FROM mission_briefs WHERE mission_id=? AND brief_id=?",
                missionId, briefId) > 0;
    }

    // ---------- HW8: mission rules, status and adding a brief from a mission ----------

    // Sets the rules (Moscow or London) a mission operates under.
    public void setMissionRules(int missionId, MissionRules rules) throws SQLException {
        if (rules == null)
            throw new IllegalArgumentException("Mission rules are required");
        requireExists("missions", missionId, "mission");
        ensureMissionColumns();
        execute("UPDATE missions SET rules=? WHERE id=?", rules.name(), missionId);
    }

    // Sets a mission Active or Inactive. Agents already on the mission stay;
    // an inactive mission just refuses new assignments (see assignAgent).
    public void setMissionStatus(int missionId, MissionStatus status) throws SQLException {
        if (status == null)
            throw new IllegalArgumentException("Mission status is required");
        requireExists("missions", missionId, "mission");
        ensureMissionColumns();
        execute("UPDATE missions SET status=? WHERE id=?", status.name(), missionId);
    }

    // True unless the mission's status is Inactive. The mission must exist.
    private boolean isMissionActive(int missionId) throws SQLException {
        ensureMissionColumns();
        return !exists("SELECT 1 FROM missions WHERE id=? AND status=?",
                missionId, MissionStatus.INACTIVE.name());
    }

    // Creates a new brief and links it to the mission in one step.
    // Allowed on inactive missions. Returns the new brief id.
    public int addBriefToMission(int missionId, String title, String date,
                                 String text) throws SQLException {
        if (title == null || title.isBlank())
            throw new IllegalArgumentException("Brief title is required");
        requireExists("missions", missionId, "mission");

        if (!connection.getAutoCommit())
            throw new SQLException("Connection must use auto-commit");

        connection.setAutoCommit(false);
        try {
            int briefId = addBrief(title.trim(), date, text == null ? "" : text);
            attachBrief(missionId, briefId);
            connection.commit();
            return briefId;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    // All missions ordered by id, with their facility, agents and briefs.
    public List<Mission> getMissions() throws SQLException {
        ensureMissionColumns();
        Map<Integer, List<Integer>> agents = loadLinks(
                "SELECT mission_id, agent_id FROM mission_agents ORDER BY mission_id, agent_id");
        Map<Integer, List<Integer>> briefs = loadLinks(
                "SELECT mission_id, brief_id FROM mission_briefs ORDER BY mission_id, brief_id");

        List<Mission> result = new ArrayList<>();
        try (Statement s = connection.createStatement();
             ResultSet r = s.executeQuery(
                     "SELECT m.id, m.title, m.brief, m.date, " +
                             "COALESCE(m.rules, 'LONDON') AS rules, " +
                             "COALESCE(m.status, 'ACTIVE') AS status, " +
                             "COALESCE(mf.facility_id, 0) AS facility_id " +
                             "FROM missions m " +
                             "LEFT JOIN mission_facilities mf ON mf.mission_id = m.id " +
                             "ORDER BY m.id")) {
            while (r.next()) {
                int id = r.getInt("id");
                result.add(new Mission(id, r.getString("title"),
                        r.getString("brief"), r.getString("date"),
                        r.getInt("facility_id"),
                        agents.getOrDefault(id, List.of()),
                        briefs.getOrDefault(id, List.of()),
                        MissionRules.valueOf(r.getString("rules")),
                        MissionStatus.valueOf(r.getString("status"))));
            }
        }
        return result;
    }

    // The mission with this id, or null if there is none.
    public Mission getMission(int missionId) throws SQLException {
        for (Mission m : getMissions())
            if (m.getId() == missionId)
                return m;
        return null;
    }

    // Every mission this agent is assigned to, ordered by mission id.
    public List<Mission> getMissionsForAgent(int agentId) throws SQLException {
        List<Mission> result = new ArrayList<>();
        for (Mission m : getMissions())
            if (m.hasAgent(agentId))
                result.add(m);
        return result;
    }

        public List<Agent> getAgentsForMission(int missionId) throws SQLException {
            List<Agent> result = new ArrayList<>();

            try (PreparedStatement p = connection.prepareStatement(
                    "SELECT a.* FROM agents a " +
                            "JOIN mission_agents ma ON ma.agent_id = a.id " +
                            "WHERE ma.mission_id=? ORDER BY a.id")) {

                p.setInt(1, missionId);

                try (ResultSet r = p.executeQuery()) {
                    while (r.next())
                        result.add(new Agent(r.getInt("id"),
                                r.getString("name"),
                                r.getString("date_of_birth"),
                                r.getString("date_of_death"),
                                r.getString("notes"),
                                r.getInt("facility_id"),
                                AgentStatus.valueOf(r.getString("status"))));
                }
            }

            return result;
        }

    public List<Brief> getBriefsForMission(int missionId) throws SQLException {
        List<Brief> result = new ArrayList<>();
        try (PreparedStatement p = connection.prepareStatement(
                "SELECT b.id, b.title, b.date, b.text FROM briefs b " +
                        "JOIN mission_briefs mb ON mb.brief_id = b.id " +
                        "WHERE mb.mission_id=? ORDER BY b.id")) {
            p.setInt(1, missionId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next())
                    result.add(new Brief(r.getInt("id"), r.getString("title"),
                            r.getString("date"), r.getString("text")));
            }
        }
        return result;
    }

    // Reads (mission_id, other_id) rows into a map. The sql is always a
    // fixed string from this class, never user input.
    private Map<Integer, List<Integer>> loadLinks(String sql) throws SQLException {
        Map<Integer, List<Integer>> links = new HashMap<>();
        try (Statement s = connection.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            while (r.next())
                links.computeIfAbsent(r.getInt(1), k -> new ArrayList<>()).add(r.getInt(2));
        }
        return links;
    }

    private boolean exists(String sql, Object... values) throws SQLException {
        try (PreparedStatement p = connection.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++)
                p.setObject(i + 1, values[i]);
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    // The table name is always a fixed string from this class, never user input.
    private void requireExists(String table, int id, String label) throws SQLException {
        if (!exists("SELECT 1 FROM " + table + " WHERE id=?", id))
            throw new IllegalArgumentException("No such " + label + ": " + id);
    }

    public boolean updateBrief(int id, String title,
                               String date, String text) throws SQLException {
        return execute("UPDATE briefs SET title=?, date=?, text=? WHERE id=?",
                title, date, text, id) > 0;
    }
    public boolean updateAgent(int id, String name, String dob,
                               String dod, String notes, int facilityId)
            throws SQLException {

        return execute("UPDATE agents SET name=?, date_of_birth=?, " +
                        "date_of_death=?, notes=?, facility_id=? WHERE id=?",
                name, dob, dod, notes, facilityId, id) > 0;
    }
    public boolean updateAgent(int id, String name, String dob,
                               String dod, String notes, int facilityId,
                               AgentStatus status) throws SQLException {

        Objects.requireNonNull(status);

        if (!connection.getAutoCommit()) {
            throw new SQLException("Connection must use auto-commit");
        }

        connection.setAutoCommit(false);

        try {
            int updated = execute(
                    "UPDATE agents SET name=?, date_of_birth=?, " +
                            "date_of_death=?, notes=?, facility_id=?, status=? WHERE id=?",
                    name, dob, dod, notes, facilityId, status.name(), id);

            if (updated > 0 && status != AgentStatus.ACTIVE) {
                execute("DELETE FROM mission_agents WHERE agent_id=?", id);
            }

            connection.commit();
            return updated > 0;

        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;

        } finally {
            connection.setAutoCommit(true);
        }
    }

    public boolean updateAgentStatus(int agentId, AgentStatus status)
            throws SQLException {

        Objects.requireNonNull(status);

        if (!connection.getAutoCommit()) {
            throw new SQLException("Connection must use auto-commit");
        }

        connection.setAutoCommit(false);

        try {
            int updated = execute(
                    "UPDATE agents SET status=? WHERE id=?",
                    status.name(), agentId);

            if (updated > 0 && status != AgentStatus.ACTIVE) {
                execute(
                        "DELETE FROM mission_agents WHERE agent_id=?",
                        agentId);
            }

            connection.commit();

            return updated > 0;

        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;

        } finally {
            connection.setAutoCommit(true);
        }
    }

    public boolean updateFacility(int id, String name,
                                  String abbreviation) throws SQLException {
        return execute("UPDATE facilities SET name=?, abbreviation=? WHERE id=?",
                name, abbreviation, id) > 0;
    }

    // ---------- HW7: creating and updating for the web forms (Member D) ----------

    // Adds a country and returns its id. Names are unique, ignoring case.
    public int addCountry(String name) throws SQLException {
        execute("INSERT INTO countries(name) VALUES (?)", name);
        return getLastInsertId();
    }

    // Renames a country. Facilities keep pointing at it, so they show the new name.
    public boolean updateCountry(int id, String name) throws SQLException {
        return execute("UPDATE countries SET name=? WHERE id=?", name, id) > 0;
    }

    // Assigns a facility to a country. A countryId of 0 means no country.
    public boolean setFacilityCountry(int facilityId, int countryId) throws SQLException {
        if (countryId == 0) {
            return execute("UPDATE facilities SET country_id=NULL WHERE id=?", facilityId) > 0;
        }
        requireExists("countries", countryId, "country");
        return execute("UPDATE facilities SET country_id=? WHERE id=?",
                countryId, facilityId) > 0;
    }

    // Changes a mission's own fields and the facility that runs it.
    // Its agents and briefs are not touched.
    public boolean updateMission(int id, String title, String brief, String date,
                                 int facilityId) throws SQLException {
        if (title == null || title.isBlank())
            throw new IllegalArgumentException("Mission title is required");
        requireExists("facilities", facilityId, "facility");
        if (execute("UPDATE missions SET title=?, brief=?, date=? WHERE id=?",
                title.trim(), brief == null ? "" : brief, date, id) == 0) {
            return false;
        }
        execute("DELETE FROM mission_facilities WHERE mission_id=?", id);
        execute("INSERT INTO mission_facilities(mission_id,facility_id) VALUES (?,?)",
                id, facilityId);
        return true;
    }

    // ---------- Deleting (integrity is kept by the foreign keys) ----------

    // Deletes a brief. Returns false if there was no brief with this id.
    public boolean deleteBrief(int id) throws SQLException {
        return execute("DELETE FROM briefs WHERE id=?", id) > 0;
    }

    // Refused while the agent is staffed on a mission, so no mission is left
    // pointing at an agent that no longer exists.
    public boolean deleteAgent(int id) throws SQLException {
        return deleteOrExplain("DELETE FROM agents WHERE id=?", id,
                "Cannot delete this agent: they are still assigned to a mission");
    }

    // Refused while agents or missions still belong to the facility,
    // so no agent or mission is left without a facility.
    public boolean deleteFacility(int id) throws SQLException {
        return deleteOrExplain("DELETE FROM facilities WHERE id=?", id,
                "Cannot delete this facility: agents or missions still belong to it");
    }

    private boolean deleteOrExplain(String sql, int id, String message) throws SQLException {
        try {
            return execute(sql, id) > 0;
        } catch (SQLException e) {
            if (String.valueOf(e.getMessage()).toUpperCase().contains("FOREIGN KEY")) {
                throw new IllegalStateException(message);
            }
            throw e;
        }
    }

    // ---------- Sample data ----------

    // Loads countries.tsv, facilities.tsv, agents.tsv and mission_briefs.tsv from the folder.
    // Each table is only filled when it is empty, so this is safe to run every time.
    // Missing files are skipped so the program still runs without them.
    // agents.tsv has no facility column, so agents are spread across the
    // facilities in order (agent 1 -> facility 1, agent 2 -> facility 2, ...).
    public int importSampleData(Path folder) throws SQLException {
        int added = importCountries(folder);

        if (getFacilities().isEmpty()) {
            for (String[] row : readTsv(folder.resolve("facilities.tsv"), 2)) {
                addFacility(row[0], row[1]);
                added++;
            }
        }

        List<Facility> facilities = getFacilities();
        if (getAgents().isEmpty() && !facilities.isEmpty()) {
            int i = 0;
            for (String[] row : readTsv(folder.resolve("agents.tsv"), 2)) {
                int facilityId = facilities.get(i % facilities.size()).getId();
                addAgent(row[0], row[1], null, null, facilityId);
                added++;
                i++;
            }
        }

        if (getBriefs().isEmpty()) {
            for (String[] row : readTsv(folder.resolve("mission_briefs.tsv"), 3)) {
                if (!row[0].equals("Title")) {
                    addBrief(row[0], row[1], row[2]);
                    added++;
                }
            }
        }
        return added;
    }

    // Loads countries.tsv (one country name per line) from the folder.
    // Only fills an empty table, so it is safe to run every time. Blank lines and
    // repeated names are skipped, and a missing file adds nothing.
    // Returns how many countries were added.
    public int importCountries(Path folder) throws SQLException {
        if (!getCountries().isEmpty())
            return 0;

        Set<String> seen = new HashSet<>();
        int added = 0;
        for (String[] row : readTsv(folder.resolve("countries.tsv"), 1)) {
            if (seen.add(row[0].toLowerCase(Locale.ROOT))) {
                execute("INSERT INTO countries(name) VALUES (?)", row[0]);
                added++;
            }
        }
        return added;
    }

    // Rows of a tab-separated file with exactly `columns` non-blank fields
    static List<String[]> readTsv(Path file, int columns) {
        List<String[]> rows = new ArrayList<>();
        if (!Files.exists(file)) {
            return rows;
        }
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] parts = line.split("\t", -1);
                if (parts.length != columns) {
                    continue;
                }
                boolean complete = true;
                for (int i = 0; i < columns; i++) {
                    parts[i] = parts[i].trim();
                    complete &= !parts[i].isEmpty();
                }
                if (complete) {
                    rows.add(parts);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read sample data: " + file, e);
        }
        return rows;
    }
}