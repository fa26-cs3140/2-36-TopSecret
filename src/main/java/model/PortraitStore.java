package model;

// Where agent portraits are kept (HW8 feature i). Portraits are image files
// saved on the server's disk, one per agent. They are not in the database.
public interface PortraitStore {

    // Largest portrait that is accepted: 2 MB
    int MAX_BYTES = 2 * 1024 * 1024;

    // Saves the image as this agent's portrait, replacing any earlier one.
    // Throws IllegalArgumentException if the agent id is not positive, or the
    // data is empty, larger than MAX_BYTES, or not a PNG, JPEG or GIF image.
    void save(int agentId, byte[] image);

    // The agent's portrait, or null if they have none
    Portrait find(int agentId);

    // Removes the agent's portrait. Returns false if there was none.
    boolean delete(int agentId);
}
