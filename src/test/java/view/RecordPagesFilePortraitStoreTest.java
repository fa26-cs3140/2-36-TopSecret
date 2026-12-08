package view;

import controller.PageResult;
import model.AuditEntry;
import model.AuditLog;
import model.FilePortraitStore;
import model.ModelDatabase;
import model.UserAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// Integration test: an agent's web page (RecordPages) shows and saves portraits
// kept on disk by FilePortraitStore (HW8 feature i).
class RecordPagesFilePortraitStoreTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2};

    @TempDir
    Path dir;

    private final UserAccount admin = new UserAccount("Admin", "Hello123", true);
    private final UserAccount standard = new UserAccount("Lina", "Hello123", false);
    private final List<String> audit = new ArrayList<>();

    private final AuditLog log = new AuditLog() {
        @Override
        public void record(String username, String action, String item) {
            audit.add(username + " " + action + " " + item);
        }

        @Override
        public List<AuditEntry> getEntries() {
            return List.of();
        }
    };

    private Connection connection;
    private ModelDatabase db;
    private Path folder;
    private RecordPages pages;
    private int ghost;

    @BeforeEach
    void setUp() throws Exception {
        connection = DriverManager.getConnection("jdbc:sqlite::memory:");
        db = new ModelDatabase(connection);
        try (Statement s = connection.createStatement()) {
            s.executeUpdate("CREATE TABLE missions (id INTEGER PRIMARY KEY, title TEXT, "
                    + "brief TEXT, date TEXT)");
        }
        db.createTables();
        int facility = db.addFacility("Langley Station", "LGS");
        ghost = db.addAgent("Ghost", null, null, null, facility);
        folder = dir.resolve("portraits");
        pages = new RecordPages(db, log, agentId -> List.of(), new FilePortraitStore(folder));
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    private String agentPage(UserAccount user) throws Exception {
        PageResult page = pages.handle("GET", "/agents/" + ghost, Map.of(), user);
        assertEquals(200, page.status());
        return page.body();
    }

    @Test
    void agentWithoutAPortraitSaysSo() throws Exception {
        String body = agentPage(standard);

        assertTrue(body.contains("<h3>Portrait</h3>"));
        assertTrue(body.contains("No portrait"));
        assertNull(pages.portrait(ghost));
    }

    @Test
    void onlyAdminsSeeTheUploadForm() throws Exception {
        assertTrue(agentPage(admin).contains("action=\"/agents/" + ghost + "/portrait\""));
        assertFalse(agentPage(standard).contains("enctype=\"multipart/form-data\""));
    }

    @Test
    void adminUploadIsSavedOnDiskAuditedAndShown() throws Exception {
        PageResult result = pages.savePortrait(ghost, PNG, admin);

        assertTrue(result.isRedirect());
        assertEquals("/agents/" + ghost, result.redirect());
        assertTrue(Files.isRegularFile(folder.resolve("agent-" + ghost + ".png")));
        assertArrayEquals(PNG, pages.portrait(ghost).getData());
        assertEquals("image/png", pages.portrait(ghost).getContentType());
        assertEquals(List.of("Admin UPDATE Agent #" + ghost + " portrait"), audit);
        assertTrue(agentPage(standard).contains("<img src=\"/agents/" + ghost + "/portrait\""));
    }

    @Test
    void fileThatIsNotAnImageIsRefusedWithTheReason() throws Exception {
        PageResult result = pages.savePortrait(ghost, "hello".getBytes(), admin);

        assertEquals(400, result.status());
        assertTrue(result.body().contains("PNG, JPEG or GIF"));
        assertTrue(result.body().contains("Back to Ghost"));
        assertNull(pages.portrait(ghost));
        assertTrue(audit.isEmpty());
    }

    @Test
    void missingFileIsRefused() throws Exception {
        assertEquals(400, pages.savePortrait(ghost, null, admin).status());
        assertEquals(400, pages.savePortrait(ghost, new byte[0], admin).status());
    }

    @Test
    void standardUserCannotUpload() throws Exception {
        PageResult result = pages.savePortrait(ghost, PNG, standard);

        assertEquals(403, result.status());
        assertNull(pages.portrait(ghost));
        assertFalse(Files.exists(folder));
    }

    @Test
    void unknownAgentHasNoPortraitAndCannotGetOne() throws Exception {
        assertEquals(404, pages.savePortrait(999, PNG, admin).status());
        assertNull(pages.portrait(999));
        assertFalse(Files.exists(folder));
    }

    @Test
    void pagesWithoutPortraitsSetUpLeaveThemOut() throws Exception {
        RecordPages plain = new RecordPages(db, log, agentId -> List.of());

        PageResult page = plain.handle("GET", "/agents/" + ghost, Map.of(), admin);

        assertFalse(page.body().contains("Portrait"));
        assertNull(plain.portrait(ghost));
        assertEquals(404, plain.savePortrait(ghost, PNG, admin).status());
    }
}
