package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;

// The audit log (Member D). Every read, create, update, or delete of content is recorded
// with who did it and when. The UI calls record(...) and getEntries().
public interface AuditLog {

    String READ = "READ";
    String CREATE = "CREATE";
    String UPDATE = "UPDATE";
    String DELETE = "DELETE";

    // Saves one event, for example record("smayan", AuditLog.READ, "Brief #3: Project Bluebird")
    void record(String username, String action, String item);

    // All events, oldest first
    List<AuditEntry> getEntries();

    // HW8 feature e: the events by one user (null or blank for everyone),
    // sorted by date, oldest or newest first.
    // This version filters getEntries(); SqliteAuditLog asks the database.
    default List<AuditEntry> getEntries(String username, boolean newestFirst) {
        List<AuditEntry> entries = new ArrayList<>();
        for (AuditEntry entry : getEntries()) {
            if (username == null || username.isBlank()
                    || username.equals(entry.getUsername())) {
                entries.add(entry);
            }
        }
        if (newestFirst) {
            Collections.reverse(entries);
        }
        return entries;
    }

    // HW8 feature e: every user that appears in the log, in alphabetical order
    default List<String> getUsernames() {
        TreeSet<String> names = new TreeSet<>();
        for (AuditEntry entry : getEntries()) {
            names.add(entry.getUsername());
        }
        return new ArrayList<>(names);
    }
}
