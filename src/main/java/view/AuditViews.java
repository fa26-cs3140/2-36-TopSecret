package view;

import model.AuditEntry;

import java.util.List;

// HW8 feature e: the web audit log with a form to filter by user and sort by date.
// The form uses GET, so the choices stay in the address (no JavaScript).
public class AuditViews {

    public String html(List<AuditEntry> entries, List<String> usernames,
                       String selectedUser, boolean newestFirst) {
        StringBuilder html = new StringBuilder("<h3>Audit Log</h3>\n");
        html.append("<form method=\"get\" action=\"/audit\">\n")
                .append("<label for=\"user\">User</label>\n")
                .append("<select id=\"user\" name=\"user\">\n")
                .append(option("", "All users", selectedUser == null || selectedUser.isEmpty()));
        for (String name : usernames) {
            html.append(option(name, name, name.equals(selectedUser)));
        }
        html.append("</select>\n")
                .append("<label for=\"sort\">Sort by date</label>\n")
                .append("<select id=\"sort\" name=\"sort\">\n")
                .append(option("asc", "Oldest first", !newestFirst))
                .append(option("desc", "Newest first", newestFirst))
                .append("</select>\n")
                .append("<button type=\"submit\">Apply</button>\n")
                .append("</form>\n");

        if (entries.isEmpty()) {
            return html.append("<p class=\"empty\">No audit entries match.</p>\n").toString();
        }
        html.append("<table>\n<thead><tr><th>Date</th><th>User</th><th>Action</th>")
                .append("<th>Item</th></tr></thead>\n<tbody>\n");
        for (AuditEntry entry : entries) {
            html.append("<tr><td>").append(WebLayout.escape(entry.getTimestamp()))
                    .append("</td><td>").append(WebLayout.escape(entry.getUsername()))
                    .append("</td><td>").append(WebLayout.escape(entry.getAction()))
                    .append("</td><td>").append(WebLayout.escape(entry.getItem()))
                    .append("</td></tr>\n");
        }
        return html.append("</tbody>\n</table>\n").toString();
    }

    private static String option(String value, String label, boolean selected) {
        return "<option value=\"" + WebLayout.escape(value) + "\""
                + (selected ? " selected" : "") + ">" + WebLayout.escape(label) + "</option>\n";
    }
}
