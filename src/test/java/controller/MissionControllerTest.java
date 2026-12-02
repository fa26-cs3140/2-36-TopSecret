//package controller;
//
//import static org.junit.jupiter.api.Assertions.*;
//import static org.mockito.Mockito.*;
//
//import model.*;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//
//class MissionControllerTest {
//    private MissionDao missionDao;
//    private AgentDao agentDao;
//    private BriefDao briefDao;
//    private MissionController controller;
//    private Mission mission;
//
//    @BeforeEach
//    void setUp() {
//        missionDao = mock(MissionDao.class);
//        agentDao = mock(AgentDao.class);
//        briefDao = mock(BriefDao.class);
//        controller = new MissionController(missionDao, agentDao, briefDao);
//        mission = new Mission(1, "Operation Test");
//        when(missionDao.findById(1)).thenReturn(mission);
//    }
//
//    // (a)
//    @Test
//    void updateRulesSavesSelectedRules() {
//        controller.updateRules(1, MissionRules.MOSCOW);
//        assertEquals(MissionRules.MOSCOW, mission.getRules());
//        verify(missionDao).save(mission);
//    }
//
//    // (b)
//    @Test
//    void updateStatusSavesSelectedStatus() {
//        controller.updateStatus(1, MissionStatus.INACTIVE);
//        assertEquals(MissionStatus.INACTIVE, mission.getStatus());
//        verify(missionDao).save(mission);
//    }
//
//    @Test
//    void assignAgentWorksWhenActive() {
//        Agent agent = new Agent(5, "Bond");
//        when(agentDao.findById(5)).thenReturn(agent);
//        controller.assignAgent(1, 5);
//        assertTrue(mission.getAgents().contains(agent));
//    }
//
//    @Test
//    void assignAgentFailsWhenInactive() {
//        mission.setStatus(MissionStatus.INACTIVE);
//        when(agentDao.findById(5)).thenReturn(new Agent(5, "Bond"));
//        assertThrows(IllegalStateException.class, () -> controller.assignAgent(1, 5));
//        assertTrue(mission.getAgents().isEmpty());
//    }
//
//    // (c)
//    @Test
//    void addBriefLinksNewBriefToMissionEvenWhenInactive() {
//        mission.setStatus(MissionStatus.INACTIVE);
//        Brief brief = controller.addBrief(1, "Title", "Content");
//        assertEquals(1, brief.getMissionId());
//        assertEquals("Title", brief.getTitle());
//        assertTrue(mission.getBriefs().contains(brief));
//        verify(briefDao).save(brief);
//    }
//
//    @Test
//    void unknownMissionThrows() {
//        when(missionDao.findById(99)).thenReturn(null);
//        assertThrows(IllegalArgumentException.class, () -> controller.addBrief(99, "T", "C"));
//        assertThrows(IllegalArgumentException.class,
//                () -> controller.updateRules(99, MissionRules.LONDON));
//    }
//}