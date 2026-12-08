package view;

import model.AuditEntry;

import java.util.List;

// HW8 feature e: the web audit log with a form to filter by user and sort by date.
// The form uses GET, so the choices stay in the address (no JavaScript).
public class AuditViews {

    public String html(List<AuditEntry> entries, List<String> usernames,
                       String selectedUser, boolean newestFirst) {
        return "";
    }
}
