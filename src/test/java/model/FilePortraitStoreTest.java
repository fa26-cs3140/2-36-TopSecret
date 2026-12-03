package model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

// Tests for saving agent portraits on disk (HW8 feature i).
// Disabled until FilePortraitStore is implemented.
@Disabled("FilePortraitStore is not implemented yet")
class FilePortraitStoreTest {

    // The first bytes that identify each image type, followed by some content
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};
    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 4, 5, 6};
    private static final byte[] GIF = {'G', 'I', 'F', '8', '9', 'a', 7, 8, 9};
    private static final byte[] OLD_GIF = {'G', 'I', 'F', '8', '7', 'a', 7, 8, 9};

    @TempDir
    Path dir;

    private Path folder;
    private PortraitStore store;

    @BeforeEach
    void setUp() {
        folder = dir.resolve("portraits");
        store = new FilePortraitStore(folder);
    }

    @Test
    void agentWithoutPortraitHasNone() {
        assertNull(store.find(7));
        assertFalse(store.delete(7));
    }

    @Test
    void savedPngCanBeFoundWithItsType() {
        store.save(7, PNG);

        Portrait portrait = store.find(7);

        assertArrayEquals(PNG, portrait.getData());
        assertEquals("image/png", portrait.getContentType());
    }

    @Test
    void jpegAndGifAreAccepted() {
        store.save(1, JPEG);
        store.save(2, GIF);
        store.save(3, OLD_GIF);

        assertEquals("image/jpeg", store.find(1).getContentType());
        assertEquals("image/gif", store.find(2).getContentType());
        assertEquals("image/gif", store.find(3).getContentType());
        assertArrayEquals(JPEG, store.find(1).getData());
    }

    @Test
    void portraitIsAFileOnDiskNamedAfterTheAgent() throws Exception {
        store.save(7, PNG);

        Path file = folder.resolve("agent-7.png");
        assertTrue(Files.isRegularFile(file));
        assertArrayEquals(PNG, Files.readAllBytes(file));
    }

    @Test
    void folderIsCreatedWhenFirstPortraitIsSaved() {
        assertFalse(Files.exists(folder));

        store.save(7, PNG);

        assertTrue(Files.isDirectory(folder));
    }

    @Test
    void newPortraitReplacesTheOldOneEvenOfAnotherType() throws Exception {
        store.save(7, PNG);

        store.save(7, JPEG);

        assertEquals("image/jpeg", store.find(7).getContentType());
        assertFalse(Files.exists(folder.resolve("agent-7.png")));
        try (var files = Files.list(folder)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void eachAgentHasTheirOwnPortrait() {
        store.save(1, PNG);
        store.save(2, GIF);

        assertEquals("image/png", store.find(1).getContentType());
        assertEquals("image/gif", store.find(2).getContentType());
        assertNull(store.find(3));
    }

    @Test
    void deleteRemovesThePortraitFile() {
        store.save(7, PNG);

        assertTrue(store.delete(7));

        assertNull(store.find(7));
        assertFalse(Files.exists(folder.resolve("agent-7.png")));
        assertFalse(store.delete(7));
    }

    @Test
    void filesThatAreNotImagesAreRejected() {
        byte[] text = "this is not an image".getBytes();
        byte[] html = "<html><script>".getBytes();
        byte[] tooShort = {(byte) 0x89, 'P'};

        assertThrows(IllegalArgumentException.class, () -> store.save(7, text));
        assertThrows(IllegalArgumentException.class, () -> store.save(7, html));
        assertThrows(IllegalArgumentException.class, () -> store.save(7, tooShort));
        assertNull(store.find(7));
    }

    @Test
    void emptyOrMissingFileIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> store.save(7, new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> store.save(7, null));
    }

    @Test
    void imageLargerThanTheLimitIsRejected() {
        byte[] tooBig = new byte[PortraitStore.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, tooBig, 0, PNG.length);
        byte[] largestAllowed = new byte[PortraitStore.MAX_BYTES];
        System.arraycopy(PNG, 0, largestAllowed, 0, PNG.length);

        assertThrows(IllegalArgumentException.class, () -> store.save(7, tooBig));
        store.save(8, largestAllowed);

        assertNull(store.find(7));
        assertEquals(PortraitStore.MAX_BYTES, store.find(8).getData().length);
    }

    @Test
    void rejectedUploadKeepsTheExistingPortrait() {
        store.save(7, PNG);

        assertThrows(IllegalArgumentException.class, () -> store.save(7, "not an image".getBytes()));

        assertArrayEquals(PNG, store.find(7).getData());
    }

    @Test
    void agentIdMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> store.save(0, PNG));
        assertThrows(IllegalArgumentException.class, () -> store.save(-1, PNG));
    }

    @Test
    void defaultFolderIsPortraits() {
        assertEquals(Path.of("portraits"), FilePortraitStore.DEFAULT_FOLDER);
    }
}
