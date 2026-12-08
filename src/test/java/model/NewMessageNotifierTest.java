package model;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// HW8 feature d: the notifier remembers who has a new message until they read it
@Disabled("Feature d: notifier not written yet")
class NewMessageNotifierTest {

    private static Message to(String agentName) {
        return new Message(1, agentName, "smayan", "hi", "2026-12-08T10:00:00");
    }

    @Test
    void nobodyHasANewMessageAtFirst() {
        NewMessageNotifier notifier = new NewMessageNotifier(false);
        assertFalse(notifier.hasNewMessage("Ghost"));
        assertFalse(notifier.hasNewMessage(null));
    }

    @Test
    void aSentMessageMarksOnlyItsRecipient() {
        NewMessageNotifier notifier = new NewMessageNotifier(false);
        notifier.messageSent(to("Ghost"));
        assertTrue(notifier.hasNewMessage("Ghost"));
        assertTrue(notifier.hasNewMessage(" Ghost "));
        assertFalse(notifier.hasNewMessage("Siren"));
    }

    @Test
    void exactModeIsCaseSensitive() {
        NewMessageNotifier notifier = new NewMessageNotifier(false);
        notifier.messageSent(to("Ghost"));
        assertFalse(notifier.hasNewMessage("ghost"));
    }

    @Test
    void ignoreCaseModeMatchesAnyCase() {
        NewMessageNotifier notifier = new NewMessageNotifier(true);
        notifier.messageSent(to("Ghost"));
        assertTrue(notifier.hasNewMessage("gHOST"));
        notifier.clear("GHOST");
        assertFalse(notifier.hasNewMessage("Ghost"));
    }

    @Test
    void clearRemovesTheIndicatorUntilTheNextMessage() {
        NewMessageNotifier notifier = new NewMessageNotifier(false);
        notifier.messageSent(to("Ghost"));
        notifier.clear("Ghost");
        assertFalse(notifier.hasNewMessage("Ghost"));
        notifier.clear(null);
        notifier.clear("Nobody");
        notifier.messageSent(to("Ghost"));
        assertTrue(notifier.hasNewMessage("Ghost"));
    }
}
