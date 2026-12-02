//package model;
//
//import static org.junit.jupiter.api.Assertions.*;
//
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//
//class ModelDatabaseMissionTest {
//    private ModelDatabase db;
//    private int missionId;
//    private int agentId;
//
//    // ADJUST THESE TWO HELPERS to your existing ModelDatabase setup/insert methods.
//    @BeforeEach
//    void setUp() {
//        db = new ModelDatabase(":memory:");
//        int facilityId = db.addFacility("HQ", "Langley", 1);
//        missionId = db.addMission("Op", "brief", "2026-12-01", facilityId).getId();
//        agentId = db.addAgent("Bond", "1920-11-11", null, "notes", facilityId).getId();
//    }
//
//    // (a) rules selector
//    @Test
//    void updateMissionRulesPersists() {
//        db.updateMissionRules(missionId, MissionRules.MOSCOW);
//        assertEquals(MissionRules.MOSCOW, db.getMission(missionId).getRules());
//        db.updateMissionRules(missionId, MissionRules.LONDON);
//        assertEquals(MissionRules.LONDON, db.getMission(missionId).getRules());
//    }
//
//    // (b) status selector
//    @Test
//    void updateMissionStatusPersists() {
//        db.updateMissionStatus(missionId, MissionStatus.INACTIVE);
//        assertEquals(MissionStatus.INACTIVE, db.getMission(missionId).getStatus());
//    }
//
//    @Test
//    void assignAgentAllowedWhenActive() {
//        db.assignAgentToMission(missionId, agentId);
//        assertTrue(db.getMission(missionId).hasAgent(agentId));
//    }
//
//    @Test
//    void assignAgentRejectedWhenInactive() {
//        db.updateMissionStatus(missionId, MissionStatus.INACTIVE);
//        assertThrows(IllegalStateException.class,
//                () -> db.assignAgentToMission(missionId, agentId));
//        assertFalse(db.getMission(missionId).hasAgent(agentId));
//    }
//
//    // (c) add brief from a mission
//    @Test
//    void addBriefToMissionLinksBrief() {
//        Brief brief = db.addBriefToMission(missionId, "Title", "2026-12-02", "Text");
//        assertEquals("Title", brief.getTitle());
//        assertTrue(db.getMission(missionId).getBriefIds().contains(brief.getId()));
//    }
//
//    @Test
//    void addBriefAllowedWhenInactive() {
//        db.updateMissionStatus(missionId, MissionStatus.INACTIVE);
//        Brief brief = db.addBriefToMission(missionId, "Title", "2026-12-02", "Text");
//        assertTrue(db.getMission(missionId).getBriefIds().contains(brief.getId()));
//    }
//
//    @Test
//    void unknownMissionRejected() {
//        assertThrows(IllegalArgumentException.class,
//                () -> db.updateMissionRules(999, MissionRules.MOSCOW));
//        assertThrows(IllegalArgumentException.class,
//                () -> db.addBriefToMission(999, "T", "2026-12-02", "X"));
//    }
//}