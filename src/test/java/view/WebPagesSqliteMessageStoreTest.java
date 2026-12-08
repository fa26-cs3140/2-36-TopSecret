package view;

import model.AuditEntry;
import model.AuditLog;
import model.FilePortraitStore;
import model.ModelDatabase;
import model.SqliteMessageStore;
import model.SqliteMissionStore;
import model.UserAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Integration test: the new message indicator on web pages, using a real
// SQLite message store (HW8 feature d)
class WebPagesSqliteMessageStoreTest {

    @TempDir
    Path dir;

    private Path file;
    private Connection connection;
    private WebPages pages;
    private final UserAccount ghost = new UserAccount("Ghost", "Hello123", false);
    private final UserAccount siren = new UserAccount("Siren", "Hello123", false);

    private final AuditLog audit = new AuditLog() {
        @Override
        public void record(String username, String action, String item) {
        }

        @Override
        public List<AuditEntry> getEntries() {
            return List.of();
        }
    };

    @BeforeEach
    void setUp() throws Exception {
        file = dir.resolve("web.db");
        connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        ModelDatabase db = new ModelDatabase(connection);
        db.createTables();
        int f = db.addFacility("Rose Garden", "RG");
        db.addAgent("Ghost", null, null, null, f);
        db.addAgent("Siren", null, null, null, f);
        pages = new WebPages(connection, new SqliteMissionStore(file), audit,
                new SqliteMessageStore(file), new FilePortraitStore(dir.resolve("portraits")));
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    @Test
    void noNoticeUntilAMessageArrives() {
        assertEquals("", pages.notice(ghost));
    }

    @Test
    void messageSentOnTheWebShowsOnTheRecipientsNextPage() {
        pages.sendMessage(siren, "Ghost", "Meet at noon.");
        assertTrue(pages.notice(ghost).contains("You have a new message."));
        assertTrue(pages.notice(ghost).contains("href=\"/messages\""));
        assertEquals("", pages.notice(siren));
    }

    @Test
    void messageSavedByTheTerminalAlsoShows() {
        new SqliteMessageStore(file).send("smayan", "Ghost", "From the terminal");
        assertTrue(pages.notice(ghost).contains("You have a new message."));
    }

    @Test
    void openingTheInboxClearsTheNotice() {
        pages.sendMessage(siren, "Ghost", "Meet at noon.");
        assertTrue(pages.renderInbox(ghost).contains("View Message"));
        assertEquals("", pages.notice(ghost));
    }

    @Test
    void webNamesMustMatchExactly() {
        pages.sendMessage(siren, "Ghost", "Meet at noon.");
        assertEquals("", pages.notice(new UserAccount("ghost", "Hello123", false)));
    }

    @Test
    void noMessageStoreMeansNoNotice() throws Exception {
        WebPages plain = new WebPages(connection, new SqliteMissionStore(file), audit, null,
                new FilePortraitStore(dir.resolve("portraits")));
        assertEquals("", plain.notice(ghost));
    }
}
