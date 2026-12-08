import controller.AccountManager;
import view.AssignmentMenu;
import model.AuditLog;
import model.CipheredUserStore;
import view.Homework5Menu;
import controller.LoginHandler;
import view.MessageMenu;
import view.MissionMenu;
import view.SearchMenu;
import view.SessionMenu;
import model.MissionStore;
import model.ModelDatabase;
import model.NewMessageNotifier;
import model.RecordSearch;
import model.SqliteAuditLog;
import model.SqliteMessageStore;
import model.SqliteMissionHistory;
import model.SqliteMissionStore;
import model.SqliteSessionStore;
import model.UserAccount;
import controller.WebController;
import view.WebPages;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Scanner;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class TopSecret {

    public static String helpText() {
        return String.join(System.lineSeparator(),
                "Usage: java TopSecret [option]",
                "",
                "Options:",
                "  (none)              Log in and open the system menus",
                "  -h                  Show this help text and exit",
                "  -web                Start the web interface at http://localhost:3002/",
                "  --change-password   Change your password and exit");
    }

    // Stops the web server and closes its database when the program exits
    static Thread shutdownHook(WebController web, Connection connection) {
        return new Thread(() -> {
            web.stop();

            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        });
    }

    public static void main(String[] args) {

        // Help needs no login, so answer it before anything else starts.
        if (args.length == 1 && args[0].equals("-h")) {
            System.out.println(helpText());
            return;
        }

        Scanner scanner = new Scanner(System.in);

        try {
            AccountManager accounts = new AccountManager(new CipheredUserStore());
            LoginHandler loginHandler = new LoginHandler(accounts, scanner, System.out);

            // Allow users to change their password.
            if (args.length == 1 && args[0].equals("--change-password")) {
                loginHandler.changePassword();
                return;
            }
            // Start web mode before terminal authentication.
            if (args.length == 1 && args[0].equals("-web")) {
                if (!accounts.hasAccounts()) {
                    System.out.println(
                            "Create a user account in terminal mode first.");
                    return;
                }

                try {
                    MissionStore webStore = new SqliteMissionStore();

                    AuditLog webAudit = new SqliteAuditLog(
                            SqliteMissionStore.DEFAULT_DB_FILE);

                    Connection webConnection = DriverManager.getConnection(
                            "jdbc:sqlite:" + SqliteMissionStore.DEFAULT_DB_FILE);

                    try {
                        ModelDatabase webDatabase =
                                new ModelDatabase(webConnection);

                        webDatabase.createTables();
                        webDatabase.importSampleData(Path.of("database"));

                        // HW8 feature h: start keeping agent mission history
                        new SqliteMissionHistory(webConnection);

                        // HW7 Part C: Connect messages to the web interface.
                        SqliteMessageStore webMessages = new SqliteMessageStore(
                                SqliteMissionStore.DEFAULT_DB_FILE);

                        // HW7 access control: sessions are saved in the database so
                        // an admin can list and delete them from the terminal.
                        WebController web = new WebController(
                                accounts,
                                new WebPages(
                                        webConnection,
                                        webStore,
                                        webAudit,
                                        webMessages
                                ),
                                WebController.PORT,
                                new SqliteSessionStore(
                                        SqliteMissionStore.DEFAULT_DB_FILE)
                        );

                        web.start();

                        Runtime.getRuntime().addShutdownHook(
                                shutdownHook(web, webConnection));

                        System.out.println(
                                "Web interface: http://localhost:3002/");

                    } catch (SQLException | RuntimeException e) {
                        webConnection.close();
                        throw e;
                    }

                } catch (SQLException e) {
                    System.out.println("Database error: " + e.getMessage());
                }

                return;
            }
            // Reject unknown command-line arguments.
            if (args.length != 0) {
                System.out.println("Unknown command.");
                return;
            }

            // Require login before accessing mission briefs.
            UserAccount user = loginHandler.authenticate();
            if (user == null) {
                return;
            }

            System.out.println("Access granted.");

            // Start the interactive menu. The database supplies the missions and search,
            // and every read or create is written to the audit log for this user.

            MissionStore store = new SqliteMissionStore();
            AuditLog audit = new SqliteAuditLog(
                    SqliteMissionStore.DEFAULT_DB_FILE);

            try (Connection connection = DriverManager.getConnection(
                    "jdbc:sqlite:" + SqliteMissionStore.DEFAULT_DB_FILE)) {

                ModelDatabase database = new ModelDatabase(connection);
                database.createTables();
                database.importSampleData(Path.of("database"));

                Homework5Menu homework5Menu = new Homework5Menu(
                        database,
                        scanner,
                        System.out,
                        audit,
                        accounts,
                        user,
                        user.isAdmin()
                );

                // HW8 feature h: keep agent mission history and show it with each agent
                homework5Menu.setMissionHistory(new SqliteMissionHistory(connection));

                // Messages for agents (Member D). Uses the same database file.
                MessageMenu messageMenu = new MessageMenu(
                        new SqliteMessageStore(SqliteMissionStore.DEFAULT_DB_FILE),
                        database, audit, user, scanner, System.out);
                messageMenu.printInboxNotice();
                // HW8 feature d: a new message shows a notice on the next menu
                messageMenu.setNotifier(new NewMessageNotifier(true));

                // Missions and agent assignments (Member A), admins only
                AssignmentMenu assignmentMenu = new AssignmentMenu(
                        database, scanner, System.out, audit);

                // HW7 (Member D): search every text field, and web session control
                SearchMenu searchMenu = new SearchMenu(
                        new RecordSearch(database), audit,
                        user.getUsername(), scanner, System.out);
                SessionMenu sessionMenu = new SessionMenu(
                        new SqliteSessionStore(SqliteMissionStore.DEFAULT_DB_FILE),
                        audit, user.getUsername(), scanner, System.out);

                while (true) {
                    messageMenu.printNewMessageNotice();
                    System.out.println("\n=== TOP SECRET SYSTEM ===");
                    System.out.println("1. Existing Mission Menu");
                    System.out.println("2. Homework 5 Records Menu");
                    System.out.println("3. Messages");
                    System.out.println("4. Search All Records");
                    if (user.isAdmin()) {
                        System.out.println("5. Missions and Assignments");
                        System.out.println("6. Web Sessions");
                    }
                    System.out.println("0. Logout");
                    System.out.print("Choose an option: ");

                    if (!scanner.hasNextLine()) {
                        break;
                    }

                    String choice = scanner.nextLine().trim();

                    switch (choice) {
                        case "1" -> new MissionMenu(
                                store, store, scanner, System.out,
                                audit, accounts, user).run();

                        case "2" -> homework5Menu.run();

                        case "3" -> messageMenu.run();

                        case "4" -> searchMenu.run();

                        case "5" -> {
                            if (user.isAdmin()) {
                                assignmentMenu.run(user.getUsername());
                            } else {
                                System.out.println("Invalid choice. Try again.");
                            }
                        }

                        case "6" -> {
                            if (user.isAdmin()) {
                                sessionMenu.run();
                            } else {
                                System.out.println("Invalid choice. Try again.");
                            }
                        }

                        case "0" -> {
                            System.out.println("Goodbye!");
                            return;
                        }

                        default -> System.out.println(
                                "Invalid choice. Try again.");
                    }
                }

            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }

        } catch (IllegalArgumentException | IllegalStateException | UncheckedIOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }


}
