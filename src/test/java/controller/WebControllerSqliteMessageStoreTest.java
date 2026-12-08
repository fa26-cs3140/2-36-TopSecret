package controller;

import model.FilePortraitStore;
import model.MemorySessionStore;
import model.ModelDatabase;
import model.SqliteAuditLog;
import model.SqliteMessageStore;
import model.SqliteMissionStore;
import model.UserAccount;
import model.UserStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import view.WebPages;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Integration test over real HTTP: a message sent on the web shows the
// recipient a new message indicator on their next page load (HW8 feature d)
class WebControllerSqliteMessageStoreTest {

    @TempDir
    Path dir;

    private final List<UserAccount> saved = new ArrayList<>();
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private Connection connection;
    private WebController controller;

    @BeforeEach
    void setUp() throws Exception {
        Path file = dir.resolve("web.db");
        connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        ModelDatabase db = new ModelDatabase(connection);
        db.createTables();
        int f = db.addFacility("Rose Garden", "RG");
        db.addAgent("Ghost", null, null, null, f);

        AccountManager accounts = new AccountManager(new UserStore() {
            @Override
            public List<UserAccount> loadAll() {
                return new ArrayList<>(saved);
            }

            @Override
            public void saveAll(List<UserAccount> users) {
                saved.clear();
                saved.addAll(users);
            }
        });
        UserAccount admin = accounts.createFirstAccount("Admin", "Hello123");
        accounts.addUser(admin, "Ghost");
        accounts.setInitialPassword("Ghost", "Hello123", "Hello123");

        WebPages pages = new WebPages(connection, new SqliteMissionStore(file),
                new SqliteAuditLog(file), new SqliteMessageStore(file),
                new FilePortraitStore(dir.resolve("portraits")));
        controller = new WebController(accounts, pages, 0, new MemorySessionStore());
        controller.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        controller.stop();
        connection.close();
    }

    private HttpResponse<String> request(String method, String path, String body, String cookie)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create("http://localhost:" + controller.getPort() + path));
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        builder.header("Content-Type", "application/x-www-form-urlencoded");
        builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String login(String username) throws Exception {
        HttpResponse<String> response = request("POST", "/login",
                "username=" + username + "&password=Hello123", null);
        assertEquals(303, response.statusCode());
        return response.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
    }

    @Test
    void indicatorShowsOnTheNextPageAndGoesAwayAfterTheInbox() throws Exception {
        String ghost = login("Ghost");
        String admin = login("Admin");
        assertFalse(request("GET", "/", "", ghost).body().contains("You have a new message."));

        assertEquals(303, request("POST", "/messages/send",
                "agentName=Ghost&text=Meet+at+noon", admin).statusCode());

        assertTrue(request("GET", "/agents", "", ghost).body().contains("You have a new message."));
        assertTrue(request("GET", "/agents/1", "", ghost).body().contains("You have a new message."));
        assertFalse(request("GET", "/agents", "", admin).body().contains("You have a new message."));

        String inbox = request("GET", "/messages", "", ghost).body();
        assertTrue(inbox.contains("View Message"));
        assertFalse(inbox.contains("You have a new message."));
        assertFalse(request("GET", "/", "", ghost).body().contains("You have a new message."));
    }
}
