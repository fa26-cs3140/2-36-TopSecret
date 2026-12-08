package model;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// HW8 feature d: remembers which users have been sent a message they have not
// looked at yet. It listens to the message store, so a new message raises an
// event here, and the next page load or terminal menu shows the indicator.
public class NewMessageNotifier implements MessageListener {

    private final boolean ignoreCase;
    private final Set<String> waiting = ConcurrentHashMap.newKeySet();

    // The terminal matches agent names ignoring case; the web view matches exactly
    public NewMessageNotifier(boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
    }

    @Override
    public void messageSent(Message message) {
        waiting.add(key(message.getAgentName()));
    }

    // True if this user was sent a message since they last read their messages
    public boolean hasNewMessage(String username) {
        return username != null && waiting.contains(key(username));
    }

    // The user has read their messages, so the indicator goes away
    public void clear(String username) {
        if (username != null) {
            waiting.remove(key(username));
        }
    }

    private String key(String name) {
        String trimmed = name.trim();
        return ignoreCase ? trimmed.toLowerCase(Locale.ROOT) : trimmed;
    }
}
