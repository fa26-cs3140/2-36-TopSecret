
import org.junit.jupiter.api.Test;
import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class TopSecretTest {

    @Test
    void runsWithNoArgumentsWithoutCrashing() {
        InputStream originalIn = System.in;

        try {
            // Simulate no keyboard input
            System.setIn(new ByteArrayInputStream(new byte[0]));

            assertDoesNotThrow(() ->
                    TopSecret.main(new String[]{})
            );

        } finally {
            System.setIn(originalIn);
        }
    }

    @Test
    void canBeConstructed() {
        assertNotNull(new TopSecret());
    }

    // The exit hook stops the web server and closes the database connection
    @Test
    void shutdownHookStopsTheServerAndClosesTheDatabase() throws Exception {
        java.sql.Connection connection =
                java.sql.DriverManager.getConnection("jdbc:sqlite::memory:");
        controller.WebController web = new controller.WebController(
                new controller.AccountManager(new model.UserStore() {
                    @Override
                    public java.util.List<model.UserAccount> loadAll() {
                        return java.util.List.of();
                    }

                    @Override
                    public void saveAll(java.util.List<model.UserAccount> users) {
                    }
                }),
                (path, user) -> "", 0);

        TopSecret.shutdownHook(web, connection).run();

        assertTrue(connection.isClosed());
        assertThrows(IllegalStateException.class, web::getPort);
        // Running it again with a closed connection still does not throw
        assertDoesNotThrow(() -> TopSecret.shutdownHook(web, connection).run());
    }
}
