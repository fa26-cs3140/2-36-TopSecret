package controller;

import model.UserAccount;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

// The default methods of WebController.Pages, for pages that only render lists
class WebControllerPagesTest {

    private final WebController.Pages pages = (path, user) -> "<p>" + path + "</p>";
    private final UserAccount user = new UserAccount("Lina", "Hello123", false);

    @Test
    void defaultsMeanNoRecordPagesPortraitsOrNotices() throws Exception {
        assertEquals("<p>/agents</p>", pages.render("/agents", user));
        assertNull(pages.handle("GET", "/agents/1", Map.of(), user));
        assertNull(pages.portrait(1));
        assertNull(pages.savePortrait(1, new byte[]{1}, user));
        assertEquals("", pages.notice(user));
    }
}
