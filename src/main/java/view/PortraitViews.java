package view;

// Shows an agent's portrait on their web page (HW8 feature i), with an upload
// form for admins. The image itself is sent by the web server from
// /agents/<id>/portrait. No JavaScript: the form posts the file directly.
public class PortraitViews {

    // The portrait (or a note that there is none), then the upload form when
    // canUpload is true
    public String html(int agentId, String agentName, boolean hasPortrait, boolean canUpload) {
        String address = "/agents/" + agentId + "/portrait";
        StringBuilder html = new StringBuilder("<h3>Portrait</h3>\n");
        if (hasPortrait) {
            html.append("<p><img src=\"").append(address).append("\" alt=\"Portrait of ")
                    .append(WebLayout.escape(agentName)).append("\" width=\"240\"></p>\n");
        } else {
            html.append("<p class=\"empty\">No portrait</p>\n");
        }
        if (canUpload) {
            html.append("<form method=\"post\" action=\"").append(address)
                    .append("\" enctype=\"multipart/form-data\">\n")
                    .append("<label for=\"portrait\">")
                    .append(hasPortrait ? "Replace the portrait" : "Upload a portrait")
                    .append(" (PNG, JPEG or GIF, up to 2 MB)</label>\n")
                    .append("<input type=\"file\" id=\"portrait\" name=\"portrait\" ")
                    .append("accept=\"image/png,image/jpeg,image/gif\" required>\n")
                    .append("<button type=\"submit\">Upload portrait</button>\n")
                    .append("</form>\n");
        }
        return html.toString();
    }
}
