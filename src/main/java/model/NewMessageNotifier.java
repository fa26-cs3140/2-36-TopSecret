package model;

// HW8 feature d: remembers which users have been sent a message they have not
// looked at yet. Stub: the methods are written in the next step.
public class NewMessageNotifier implements MessageListener {

    private final boolean ignoreCase;

    // The terminal matches agent names ignoring case; the web view matches exactly
    public NewMessageNotifier(boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
    }

    @Override
    public void messageSent(Message message) {
    }

    // True if this user was sent a message since they last read their messages
    public boolean hasNewMessage(String username) {
        return false;
    }

    // The user has read their messages, so the indicator goes away
    public void clear(String username) {
    }
}
