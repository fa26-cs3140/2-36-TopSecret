package view;

import controller.PageResult;
import model.AuditEntry;
import model.AuditLog;
import model.Mission;
import model.MissionRules;
import model.MissionStatus;
import model.ModelDatabase;
import model.UserAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// HW8 features a, b, c on the web: the mission rules and status selectors, and
// adding a brief from a mission's page (Lucas Ung)
class RecordPagesMissionRulesTest {

    private final UserAccount admin = new UserAccount("Admin", "Hello123", true);
    private final UserAccount standard = new UserAccount("Lina", "Hello123", false);
    private final List<String> audit = new ArrayList<>();

    private Connection connection;
    private ModelDatabase db;
    private RecordPages pages;
    private int langley;
    private int ghost;
    private int skyfall;

    @BeforeEach
    void setUp() throws Exception {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        db = new ModelDatabase(connection);
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("CREATE TABLE missions (id INTEGER PRIMARY KEY, title TEXT, "
                    + "brief TEXT, date TEXT, UNIQUE(title, date))");
        }
        db.createTables();
        langley = db.addFacility("Langley Station", "LGS");
        ghost = db.addAgent("Ghost", null, null, null, langley);
        skyfall = db.addMission("Skyfall", "Recover the drive", "2010-11-12", langley);
        pages = new RecordPages(db, new AuditLog() {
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

    private Mission mission(int id) throws Exception {
        for (Mission m : db.getMissions()) {
            if (m.getId() == id) {
                return m;
            }
        }
        return null;
    }

    private Map<String, String> missionForm(String rules, String status) {
        Map<String, String> form = new HashMap<>(Map.of("title", "Skyfall",
                "brief", "Recover the drive", "date", "2010-11-12",
                "facilityId", String.valueOf(langley)));
        if (rules != null) {
            form.put("rules", rules);
        }
        if (status != null) {
            form.put("status", status);
        }
        return form;
    }

    @Test
    void missionPageShowsRulesAndStatus() throws Exception {
        String body = pages.handle("GET", "/missions/" + skyfall, Map.of(), standard).body();
        assertTrue(body.contains("London Rules"));
        assertTrue(body.contains("Active"));
    }

    @Test
    void editFormHasRulesAndStatusSelectors() throws Exception {
        String body = pages.handle("GET", "/missions/edit", Map.of("id", "" + skyfall), admin).body();
        assertTrue(body.contains("name=\"rules\""));
        assertTrue(body.contains("Moscow Rules"));
        assertTrue(body.contains("name=\"status\""));
        assertTrue(body.contains("Inactive"));
        assertTrue(pages.handle("GET", "/missions/new", Map.of(), admin).body()
                .contains("name=\"rules\""));
    }

    @Test
    void savingChangesRulesAndStatusAndAuditsIt() throws Exception {
        PageResult saved = pages.handle("POST", "/missions/edit",
                withId(missionForm("MOSCOW", "INACTIVE")), admin);
        assertEquals("/missions/" + skyfall, saved.redirect());
        assertEquals(MissionRules.MOSCOW, mission(skyfall).getRules());
        assertEquals(MissionStatus.INACTIVE, mission(skyfall).getStatus());
        assertTrue(audit.contains("Admin UPDATE Mission #" + skyfall
                + " rules Moscow Rules, status Inactive"));
    }

    @Test
    void unchangedRulesAndStatusAreNotAuditedAgain() throws Exception {
        pages.handle("POST", "/missions/edit", withId(missionForm(null, null)), admin);
        assertTrue(audit.stream().noneMatch(a -> a.contains("rules")));
        assertEquals(MissionRules.LONDON, mission(skyfall).getRules());
    }

    @Test
    void inactiveMissionRefusesAgentsButTakesBriefs() throws Exception {
        pages.handle("POST", "/missions/edit",
                withId(missionForm("LONDON", "INACTIVE")), admin);
        assertThrows(IllegalStateException.class, () -> db.assignAgent(skyfall, ghost));
        PageResult added = pages.handle("POST", "/briefs/new",
                Map.of("missionId", "" + skyfall, "title", "Late note",
                        "date", "2010-12-01", "text", "Still useful"), admin);
        assertEquals("/missions/" + skyfall, added.redirect());
        assertEquals(1, db.getBriefsForMission(skyfall).size());
    }

    @Test
    void badChoicesShowAnError() throws Exception {
        PageResult rules = pages.handle("POST", "/missions/edit",
                withId(missionForm("PARIS", "ACTIVE")), admin);
        assertEquals(400, rules.status());
        assertTrue(rules.body().contains("Please select Moscow Rules or London Rules."));
        PageResult status = pages.handle("POST", "/missions/edit",
                withId(missionForm("LONDON", "PAUSED")), admin);
        assertTrue(status.body().contains("Please select Active or Inactive."));
    }

    @Test
    void addBriefLinkIsForAdminsOnly() throws Exception {
        assertTrue(pages.handle("GET", "/missions/" + skyfall, Map.of(), admin).body()
                .contains("href=\"/briefs/new?missionId=" + skyfall + "\""));
        assertFalse(pages.handle("GET", "/missions/" + skyfall, Map.of(), standard).body()
                .contains("Add brief"));
    }

    @Test
    void briefFormFromAMissionIsLinkedToIt() throws Exception {
        String body = pages.handle("GET", "/briefs/new",
                Map.of("missionId", "" + skyfall), admin).body();
        assertTrue(body.contains("For mission:"));
        assertTrue(body.contains("action=\"/briefs/new?missionId=" + skyfall + "\""));

        PageResult added = pages.handle("POST", "/briefs/new",
                Map.of("missionId", "" + skyfall, "title", "Drop site",
                        "date", "2010-11-13", "text", "Under the bridge"), admin);
        assertEquals("/missions/" + skyfall, added.redirect());
        assertEquals("Drop site", db.getBriefsForMission(skyfall).get(0).getTitle());
        assertTrue(audit.stream().anyMatch(a -> a.endsWith("for Mission #" + skyfall)));
    }

    @Test
    void missingTextKeepsTheMissionOnTheForm() throws Exception {
        PageResult result = pages.handle("POST", "/briefs/new",
                Map.of("missionId", "" + skyfall, "title", "Drop site",
                        "date", "2010-11-13", "text", " "), admin);
        assertEquals(400, result.status());
        assertTrue(result.body().contains("For mission:"));
    }

    @Test
    void unknownMissionMakesAnUnlinkedBrief() throws Exception {
        assertFalse(pages.handle("GET", "/briefs/new", Map.of("missionId", "999"), admin)
                .body().contains("For mission:"));
        PageResult added = pages.handle("POST", "/briefs/new",
                Map.of("missionId", "999", "title", "Loose", "date", "2010-11-13",
                        "text", "No mission"), admin);
        assertTrue(added.redirect().startsWith("/briefs/"));
    }

    private Map<String, String> withId(Map<String, String> form) {
        form.put("id", String.valueOf(skyfall));
        return form;
    }
}
