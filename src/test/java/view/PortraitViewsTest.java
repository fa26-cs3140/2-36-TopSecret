package view;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Tests for showing an agent's portrait and the upload form (HW8 feature i).
// Disabled until PortraitViews is implemented.
@Disabled("PortraitViews is not implemented yet")
class PortraitViewsTest {

    private final PortraitViews views = new PortraitViews();

    @Test
    void agentWithAPortraitShowsTheImage() {
        String html = views.html(7, "Ghost", true, false);

        assertTrue(html.contains("<h3>Portrait</h3>"));
        assertTrue(html.contains("<img src=\"/agents/7/portrait\" alt=\"Portrait of Ghost\""));
        assertFalse(html.contains("No portrait"));
    }

    @Test
    void agentWithoutAPortraitSaysSo() {
        String html = views.html(7, "Ghost", false, false);

        assertTrue(html.contains("No portrait"));
        assertFalse(html.contains("<img"));
    }

    @Test
    void agentNameIsEscapedInTheDescription() {
        String html = views.html(7, "Ghost \"<b>\"", true, false);

        assertTrue(html.contains("alt=\"Portrait of Ghost &quot;&lt;b&gt;&quot;\""));
    }

    @Test
    void uploadFormIsOnlyShownWhenAllowed() {
        assertFalse(views.html(7, "Ghost", false, false).contains("<form"));
        assertTrue(views.html(7, "Ghost", false, true).contains("<form"));
    }

    @Test
    void uploadFormSendsTheFileToTheAgentsPortraitAddress() {
        String html = views.html(7, "Ghost", false, true);

        assertTrue(html.contains("<form method=\"post\" action=\"/agents/7/portrait\" "
                + "enctype=\"multipart/form-data\">"));
        assertTrue(html.contains("<input type=\"file\" id=\"portrait\" name=\"portrait\" "
                + "accept=\"image/png,image/jpeg,image/gif\" required>"));
        assertTrue(html.contains("<button type=\"submit\">Upload portrait</button>"));
        assertTrue(html.contains("Upload a portrait (PNG, JPEG or GIF, up to 2 MB)"));
    }

    @Test
    void formSaysReplaceWhenThereIsAlreadyAPortrait() {
        assertTrue(views.html(7, "Ghost", true, true).contains("Replace the portrait"));
    }

    @Test
    void noJavaScript() {
        String html = views.html(7, "Ghost", true, true);

        assertFalse(html.contains("<script"));
        assertFalse(html.contains("onclick"));
        assertFalse(html.contains("onchange"));
    }
}
