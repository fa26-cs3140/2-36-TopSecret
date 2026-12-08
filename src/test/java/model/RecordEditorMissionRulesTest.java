package model;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// HW8 features a, b, c: RecordEditor saves mission rules and status, and a brief
// added from a mission, writing each change to the audit log (Lucas Ung)
class RecordEditorMissionRulesTest {

    private final List<String> audit = new ArrayList<>();
    private Connection connection;
    private ModelDatabase db;
    private RecordEditor editor;
    private int mission;

    @BeforeEach
    void setUp() throws Exception {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        db = new ModelDatabase(connection);
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("CREATE TABLE missions (id INTEGER PRIMARY KEY, title TEXT, "
                    + "brief TEXT, date TEXT, UNIQUE(title, date))");
        }
        db.createTables();
        int facility = db.addFacility("Langley Station", "LGS");
        mission = db.addMission("Skyfall", "Recover the drive", "2010-11-12", facility);
        editor = new RecordEditor(db, new AuditLog() {
            @Override
            public void record(String username, String action, String item) {
                audit.add(username + " " + action + " " + item);
            }

            @Override
            public List<AuditEntry> getEntries() {
                return List.of();
            }
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    @Test
    void rulesAndStatusAreSavedAndAudited() throws Exception {
        editor.saveMissionRulesAndStatus("lucas", mission, MissionRules.MOSCOW, MissionStatus.INACTIVE);
        Mission m = db.getMissions().get(0);
        assertEquals(MissionRules.MOSCOW, m.getRules());
        assertEquals(MissionStatus.INACTIVE, m.getStatus());
        assertEquals(List.of("lucas UPDATE Mission #" + mission
                + " rules Moscow Rules, status Inactive"), audit);
    }

    @Test
    void briefForMissionIsLinkedAndAudited() throws Exception {
        int brief = editor.saveBriefForMission("lucas", mission, " Drop site ", "2010-11-13", "Bridge");
        assertEquals(brief, db.getBriefsForMission(mission).get(0).getId());
        assertEquals("Drop site", db.getBriefsForMission(mission).get(0).getTitle());
        assertEquals(List.of("lucas CREATE Brief #" + brief + " for Mission #" + mission), audit);
    }

    @Test
    void briefForMissionNeedsEveryField() {
        assertThrows(IllegalArgumentException.class,
                () -> editor.saveBriefForMission("lucas", mission, "", "2010-11-13", "x"));
        assertThrows(IllegalArgumentException.class,
                () -> editor.saveBriefForMission("lucas", mission, "t", null, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> editor.saveBriefForMission("lucas", mission, "t", "2010-11-13", " "));
        assertThrows(IllegalArgumentException.class,
                () -> editor.saveBriefForMission("lucas", 999, "t", "2010-11-13", "x"));
        assertTrue(audit.isEmpty());
    }
}
