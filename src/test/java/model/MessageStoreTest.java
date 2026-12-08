package model;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// HW8 feature d: a store that does not raise events can ignore listeners safely
class MessageStoreTest {

    private final MessageStore plain = new MessageStore() {
        @Override
        public Message send(String sender, String agentName, String text) {
            return new Message(1, agentName, sender, text, "now");
        }

        @Override
        public List<Message> getMessagesFor(String username) {
            return List.of();
        }

        @Override
        public List<Message> getMessagesForExactRecipient(String username) {
            return List.of();
        }

        @Override
        public Message getMessage(int messageId, String username) {
            return null;
        }

        @Override
        public void markAsRead(int messageId, String username) {
        }
    };

    @Test
    void defaultListenerMethodsDoNothing() {
        List<Message> heard = new ArrayList<>();
        plain.addListener(heard::add);
        plain.send("smayan", "Ghost", "hi");
        plain.checkForNewMessages();
        assertTrue(heard.isEmpty());
    }
}
