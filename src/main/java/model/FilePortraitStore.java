package model;

import java.nio.file.Path;

// Portraits saved as files in one folder on disk (HW8 feature i),
// named after the agent: agent-7.png, agent-12.jpg, and so on.
// Stub: implemented in a later commit.
public class FilePortraitStore implements PortraitStore {

    // Folder used when the program runs normally
    public static final Path DEFAULT_FOLDER = Path.of("portraits");

    public FilePortraitStore(Path folder) {
    }

    @Override
    public void save(int agentId, byte[] image) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Portrait find(int agentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public boolean delete(int agentId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
