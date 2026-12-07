package model;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

// Portraits saved as files in one folder on disk (HW8 feature i),
// named after the agent: agent-7.png, agent-12.jpg, and so on.
// The file name is built from the agent's id only, never from anything the
// user typed or uploaded, so an upload cannot write outside the folder.
public class FilePortraitStore implements PortraitStore {

    // Folder used when the program runs normally
    public static final Path DEFAULT_FOLDER = Path.of("portraits");

    // File extension -> type sent to the browser
    private static final Map<String, String> TYPES = new LinkedHashMap<>();

    static {
        TYPES.put("png", "image/png");
        TYPES.put("jpg", "image/jpeg");
        TYPES.put("gif", "image/gif");
    }

    private final Path folder;

    public FilePortraitStore(Path folder) {
        this.folder = folder;
    }

    @Override
    public void save(int agentId, byte[] image) {
        requireAgent(agentId);
        if (image == null || image.length == 0) {
            throw new IllegalArgumentException("Choose an image file to upload");
        }
        if (image.length > MAX_BYTES) {
            throw new IllegalArgumentException("The image is larger than 2 MB");
        }
        String extension = extensionFor(image);
        if (extension == null) {
            throw new IllegalArgumentException("The file must be a PNG, JPEG or GIF image");
        }
        try {
            Files.createDirectories(folder);
            delete(agentId);
            Files.write(file(agentId, extension), image);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot save the portrait", e);
        }
    }

    @Override
    public Portrait find(int agentId) {
        for (Map.Entry<String, String> type : TYPES.entrySet()) {
            Path file = file(agentId, type.getKey());
            if (Files.isRegularFile(file)) {
                try {
                    return new Portrait(Files.readAllBytes(file), type.getValue());
                } catch (IOException e) {
                    throw new UncheckedIOException("Cannot read the portrait", e);
                }
            }
        }
        return null;
    }

    @Override
    public boolean delete(int agentId) {
        boolean deleted = false;
        for (String extension : TYPES.keySet()) {
            try {
                deleted |= Files.deleteIfExists(file(agentId, extension));
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot delete the portrait", e);
            }
        }
        return deleted;
    }

    private Path file(int agentId, String extension) {
        return folder.resolve("agent-" + agentId + "." + extension);
    }

    private static void requireAgent(int agentId) {
        if (agentId <= 0) {
            throw new IllegalArgumentException("Unknown agent");
        }
    }

    // Decides the type from the first bytes of the file, not from its name
    private static String extensionFor(byte[] image) {
        if (startsWith(image, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return "png";
        }
        if (startsWith(image, 0xFF, 0xD8, 0xFF)) {
            return "jpg";
        }
        if (startsWith(image, 'G', 'I', 'F', '8', '7', 'a')
                || startsWith(image, 'G', 'I', 'F', '8', '9', 'a')) {
            return "gif";
        }
        return null;
    }

    private static boolean startsWith(byte[] data, int... prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((data[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
