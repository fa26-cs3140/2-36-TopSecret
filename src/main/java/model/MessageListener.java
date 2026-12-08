package model;

// HW8 feature d: told about every new message as it arrives (observer).
// The message store raises the event; listeners such as NewMessageNotifier react.
public interface MessageListener {

    // Called once for each new message, oldest first
    void messageSent(Message message);
}
