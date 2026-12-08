package controller;

import model.AuditEntry;
import model.AuditLog;
import model.FilePortraitStore;
import model.ModelDatabase;
import model.PortraitStore;
import model.SqliteMissionStore;
import model.UserAccount;
import model.UserStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import view.WebPages;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Integration test over real HTTP: uploading an agent's portrait through the
// web server (WebController + WebPages) into a FilePortraitStore folder, then
// getting the image back (HW8 feature i).
class WebControllerFilePortraitStoreTest {

    private static final String BOUNDARY = "----TopSecretTestBoundary";
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A,
            '\r', '\n', '-', '-', 9, 8, 7};

    @TempDir
    Path dir;

    private final List<UserAccount> saved = new ArrayList<>();
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).build();

    private Connection connection;
    private Path folder;
    private WebController controller;
    private int ghost;
    private String adminCookie;
    private String standardCookie;

    @BeforeEach
    void setUp() throws Exception {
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
        accounts.addUser(admin, "Lina");
        accounts.setInitialPassword("Lina", "Hello123", "Hello123");

        Path file = dir.resolve("web.db");
        SqliteMissionStore store = new SqliteMissionStore(file);
        connection = DriverManager.getConnection("jdbc:sqlite:" + file);
        ModelDatabase db = new ModelDatabase(connection);
        db.createTables();
        ghost = db.addAgent("Ghost", null, null, null, db.addFacility("Langley Station", "LGS"));
        folder = dir.resolve("portraits");
        WebPages pages = new WebPages(connection, store, new AuditLog() {
            @Override
            public void record(String username, String action, String item) {
            }

            @Override
            public List<AuditEntry> getEntries() {
                return List.of();
            }
        }, null, new FilePortraitStore(folder));

        controller = new WebController(accounts, pages, 0);
        controller.start();
        adminCookie = login("Admin");
        standardCookie = login("Lina");
    }

    @AfterEach
    void tearDown() throws Exception {
        controller.stop();
        connection.close();
    }

    private String url(String path) {
        return "http://localhost:" + controller.getPort() + path;
    }

    private String login(String username) throws Exception {
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(url("/login")))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=" + username + "&password=Hello123"))
                .build(), HttpResponse.BodyHandlers.ofString());
        return response.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
    }

    // The body a browser sends for a form with one file field
    private static byte[] multipart(String field, byte[] data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(("--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"" + field
                + "\"; filename=\"ghost.png\"\r\nContent-Type: image/png\r\n\r\n")
                .getBytes(StandardCharsets.UTF_8));
        out.writeBytes(data);
        out.writeBytes(("\r\n--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private HttpResponse<String> upload(String cookie, String type, byte[] body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url("/agents/" + ghost + "/portrait")))
                .POST(HttpRequest.BodyPublishers.ofByteArray(body));
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        if (type != null) {
            request.header("Content-Type", type);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> uploadPng(String cookie) throws Exception {
        return upload(cookie, "multipart/form-data; boundary=" + BOUNDARY, multipart("portrait", PNG));
    }

    private HttpResponse<byte[]> getImage(String cookie) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url("/agents/" + ghost + "/portrait")));
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    }

    private String agentPage(String cookie) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url("/agents/" + ghost)))
                .header("Cookie", cookie).build(), HttpResponse.BodyHandlers.ofString()).body();
    }

    @Test
    void adminUploadsAPortraitAndEveryoneCanSeeIt() throws Exception {
        HttpResponse<String> response = uploadPng(adminCookie);

        assertEquals(303, response.statusCode());
        assertEquals("/agents/" + ghost, response.headers().firstValue("Location").orElseThrow());
        assertArrayEquals(PNG, Files.readAllBytes(folder.resolve("agent-" + ghost + ".png")));

        HttpResponse<byte[]> image = getImage(standardCookie);
        assertEquals(200, image.statusCode());
        assertArrayEquals(PNG, image.body());
        assertEquals("image/png", image.headers().firstValue("Content-Type").orElseThrow());
        assertEquals("no-store", image.headers().firstValue("Cache-Control").orElseThrow());
        assertTrue(agentPage(standardCookie).contains("<img src=\"/agents/" + ghost + "/portrait\""));
    }

    @Test
    void agentPageHasTheUploadFormForAdminsOnly() throws Exception {
        assertTrue(agentPage(adminCookie).contains("enctype=\"multipart/form-data\""));
        assertFalse(agentPage(standardCookie).contains("enctype=\"multipart/form-data\""));
        assertTrue(agentPage(standardCookie).contains("No portrait"));
    }

    @Test
    void agentWithoutAPortraitGivesNotFound() throws Exception {
        assertEquals(404, getImage(adminCookie).statusCode());
    }

    @Test
    void portraitNeedsALogin() throws Exception {
        uploadPng(adminCookie);

        assertEquals(303, getImage(null).statusCode());
        assertEquals(303, uploadPng(null).statusCode());
    }

    @Test
    void standardUserCannotUpload() throws Exception {
        assertEquals(403, uploadPng(standardCookie).statusCode());
        assertFalse(Files.exists(folder));
    }

    @Test
    void fileThatIsNotAnImageIsRefused() throws Exception {
        HttpResponse<String> response = upload(adminCookie, "multipart/form-data; boundary=" + BOUNDARY,
                multipart("portrait", "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)));

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("PNG, JPEG or GIF"));
        assertEquals(404, getImage(adminCookie).statusCode());
    }

    @Test
    void formWithoutAPortraitFieldIsRefused() throws Exception {
        HttpResponse<String> response = upload(adminCookie, "multipart/form-data; boundary=" + BOUNDARY,
                multipart("other", PNG));

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("Choose an image file"));
    }

    @Test
    void uploadThatIsNotAMultipartFormIsRefused() throws Exception {
        HttpResponse<String> response = upload(adminCookie, "application/x-www-form-urlencoded",
                "portrait=abc".getBytes(StandardCharsets.UTF_8));

        assertEquals(400, response.statusCode());
        assertTrue(response.body().contains("Not a file upload form"));
        assertEquals(400, upload(adminCookie, null, new byte[0]).statusCode());
    }

    @Test
    void imageOverTheLimitIsRefused() throws Exception {
        byte[] huge = new byte[PortraitStore.MAX_BYTES + 70 * 1024];
        System.arraycopy(PNG, 0, huge, 0, PNG.length);

        HttpResponse<String> response = upload(adminCookie,
                "multipart/form-data; boundary=" + BOUNDARY, multipart("portrait", huge));

        assertEquals(413, response.statusCode());
        assertFalse(Files.exists(folder));
    }

    @Test
    void unknownAgentGivesNotFound() throws Exception {
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(url("/agents/999/portrait")))
                .header("Cookie", adminCookie)
                .header("Content-Type", "multipart/form-data; boundary=" + BOUNDARY)
                .POST(HttpRequest.BodyPublishers.ofByteArray(multipart("portrait", PNG)))
                .build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(404, response.statusCode());
        assertFalse(Files.exists(folder));
    }

    @Test
    void otherMethodsAreNotAllowed() throws Exception {
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(url("/agents/" + ghost + "/portrait")))
                .header("Cookie", adminCookie)
                .method("DELETE", HttpRequest.BodyPublishers.noBody())
                .build(), HttpResponse.BodyHandlers.ofString());

        assertEquals(405, response.statusCode());
    }
}
