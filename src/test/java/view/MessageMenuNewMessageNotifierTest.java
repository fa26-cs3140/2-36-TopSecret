package view;

import model.AuditLog;
import model.ModelDatabase;
import model.NewMessageNotifier;
import model.SqliteAuditLog;
import model.SqliteMessageStore;
import model.UserAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

// HW8 feature d: the terminal shows a notice on the next menu after a message
// arrives, until the user reads their messages
class MessageMenuNewMessageNotifierTest {

    @TempDir
    Path dir;

    private Path db;
    private Connection connection;
    private ModelDatabase database;
    private AuditLog audit;
    private final UserAccount ghost = new UserAccount("ghost", "Secret1", false);

    @BeforeEach
    void setUp() throws Exception {
        db = dir.resolve("test.db");
        connection = DriverManager.getConnection("jdbc:sqlite:" + db);
        database = new ModelDatabase(connection);
        database.createTables();
        int f = database.addFacility("Rose Garden", "RG");
        database.addAgent("Ghost", null, null, null, f);
        audit = new SqliteAuditLog(db);
    }

    @AfterEach
    void tearDown() throws Exception {
        connection.close();
    }

    private MessageMenu menu(SqliteMessageStore store, String input, ByteArrayOutputStream out) {
        return new MessageMenu(store, database, audit, ghost,
                new Scanner(input), new PrintStream(out, true));
    }

    @Test
    void noticeAppearsAfterAMessageFromAnotherUserAndClearsWhenRead() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        SqliteMessageStore store = new SqliteMessageStore(db);
        MessageMenu menu = menu(store, "2\n0\n", out);
        menu.setNotifier(new NewMessageNotifier(true));

        menu.printNewMessageNotice();
        assertFalse(out.toString().contains("new message"));

        // Another user, in another copy of the program, sends Ghost a message
        new SqliteMessageStore(db).send("smayan", "Ghost", "Meet at noon.");
        menu.printNewMessageNotice();
        assertTrue(out.toString().contains("*** You have a new message."));

        menu.run();
        out.reset();
        menu.printNewMessageNotice();
        assertFalse(out.toString().contains("new message"));
    }

    @Test
    void sendingInThisProgramAlsoRaisesTheNotice() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        SqliteMessageStore store = new SqliteMessageStore(db);
        MessageMenu menu = menu(store, "1\nGhost\nNote to self\n0\n", out);
        menu.setNotifier(new NewMessageNotifier(true));
        menu.run();
        out.reset();
        menu.printNewMessageNotice();
        assertTrue(out.toString().contains("*** You have a new message."));
    }

    @Test
    void otherUsersDoNotSeeTheNotice() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        SqliteMessageStore store = new SqliteMessageStore(db);
        MessageMenu menu = new MessageMenu(store, database, audit,
                new UserAccount("smayan", "Secret1", false), new Scanner(""), new PrintStream(out, true));
        menu.setNotifier(new NewMessageNotifier(true));
        store.send("lina", "Ghost", "hi");
        menu.printNewMessageNotice();
        assertFalse(out.toString().contains("new message"));
    }

    @Test
    void withoutANotifierNothingIsShown() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        SqliteMessageStore store = new SqliteMessageStore(db);
        MessageMenu menu = menu(store, "2\n0\n", out);
        store.send("smayan", "Ghost", "hi");
        menu.printNewMessageNotice();
        menu.run();
        assertFalse(out.toString().contains("new message"));
    }
}
