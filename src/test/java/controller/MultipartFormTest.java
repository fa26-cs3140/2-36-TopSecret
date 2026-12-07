package controller;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

// Tests for reading a file upload form (HW8 feature i).
// Disabled until MultipartForm is implemented.
@Disabled("MultipartForm is not implemented yet")
class MultipartFormTest {

    private static final String BOUNDARY = "----WebKitFormBoundaryAbC123";
    private static final String TYPE = "multipart/form-data; boundary=" + BOUNDARY;

    // Image bytes that include line breaks and dashes, like a real file can
    private static final byte[] IMAGE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n',
            0, (byte) 0xFF, '-', '-', '\r', '\n', '-', '-', 'x', 7};

    // Builds a request body the way a browser does
    private static class Body {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        Body field(String name, String value) {
            write("--" + BOUNDARY + "\r\n"
                    + "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
            write(value);
            write("\r\n");
            return this;
        }

        Body file(String name, String filename, byte[] data) {
            write("--" + BOUNDARY + "\r\n"
                    + "Content-Disposition: form-data; name=\"" + name + "\"; filename=\""
                    + filename + "\"\r\nContent-Type: image/png\r\n\r\n");
            out.writeBytes(data);
            write("\r\n");
            return this;
        }

        byte[] end() {
            write("--" + BOUNDARY + "--\r\n");
            return out.toByteArray();
        }

        private void write(String text) {
            out.writeBytes(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    @Test
    void readsTheUploadedFileExactly() {
        MultipartForm form = new MultipartForm(TYPE,
                new Body().file("portrait", "ghost.png", IMAGE).end());

        assertArrayEquals(IMAGE, form.file("portrait"));
        assertEquals("ghost.png", form.filename("portrait"));
    }

    @Test
    void readsTextFieldsNextToTheFile() {
        MultipartForm form = new MultipartForm(TYPE, new Body()
                .field("id", "7")
                .file("portrait", "ghost.png", IMAGE)
                .field("note", "Ünïcode & <tags>")
                .end());

        assertEquals("7", form.text("id"));
        assertEquals("Ünïcode & <tags>", form.text("note"));
        assertArrayEquals(IMAGE, form.file("portrait"));
        assertNull(form.filename("id"));
    }

    @Test
    void fieldThatIsNotInTheFormIsNull() {
        MultipartForm form = new MultipartForm(TYPE, new Body().field("id", "7").end());

        assertNull(form.file("portrait"));
        assertNull(form.filename("portrait"));
        assertNull(form.text("portrait"));
    }

    @Test
    void noFileChosenGivesAnEmptyFile() {
        MultipartForm form = new MultipartForm(TYPE,
                new Body().file("portrait", "", new byte[0]).end());

        assertEquals(0, form.file("portrait").length);
        assertEquals("", form.filename("portrait"));
    }

    @Test
    void emptyTextFieldIsAnEmptyString() {
        MultipartForm form = new MultipartForm(TYPE, new Body().field("note", "").end());

        assertEquals("", form.text("note"));
    }

    @Test
    void formWithNoFieldsIsEmpty() {
        MultipartForm form = new MultipartForm(TYPE, new Body().end());

        assertNull(form.text("id"));
    }

    @Test
    void boundaryMayBeQuotedOrFollowedByMoreSettings() {
        byte[] body = new Body().field("id", "7").end();

        assertEquals("7", new MultipartForm(
                "multipart/form-data; boundary=\"" + BOUNDARY + "\"", body).text("id"));
        assertEquals("7", new MultipartForm(
                "Multipart/Form-Data; boundary=" + BOUNDARY + "; charset=UTF-8", body).text("id"));
    }

    @Test
    void textBeforeTheFirstBoundaryIsIgnored() {
        byte[] body = new Body().field("id", "7").end();
        byte[] withPreamble = new byte[body.length + 9];
        System.arraycopy("ignored\r\n".getBytes(StandardCharsets.UTF_8), 0, withPreamble, 0, 9);
        System.arraycopy(body, 0, withPreamble, 9, body.length);

        assertEquals("7", new MultipartForm(TYPE, withPreamble).text("id"));
    }

    @Test
    void ordinaryFormsAreRejected() {
        byte[] body = "name=Ghost".getBytes(StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class,
                () -> new MultipartForm("application/x-www-form-urlencoded", body));
        assertThrows(IllegalArgumentException.class, () -> new MultipartForm(null, body));
    }

    @Test
    void missingBoundaryOrBodyIsRejected() {
        byte[] body = new Body().field("id", "7").end();

        assertThrows(IllegalArgumentException.class,
                () -> new MultipartForm("multipart/form-data", body));
        assertThrows(IllegalArgumentException.class, () -> new MultipartForm(TYPE, null));
    }

    @Test
    void bodyThatDoesNotMatchTheBoundaryIsRejected() {
        byte[] other = "--some-other-boundary\r\n\r\nx\r\n--some-other-boundary--\r\n"
                .getBytes(StandardCharsets.UTF_8);

        assertThrows(IllegalArgumentException.class, () -> new MultipartForm(TYPE, other));
        assertThrows(IllegalArgumentException.class, () -> new MultipartForm(TYPE, new byte[0]));
    }

    @Test
    void bodyThatIsCutOffIsRejected() {
        byte[] whole = new Body().file("portrait", "ghost.png", IMAGE).end();
        byte[] cutInContent = java.util.Arrays.copyOf(whole, whole.length - 40);
        byte[] cutInHeaders = java.util.Arrays.copyOf(whole, BOUNDARY.length() + 20);

        assertThrows(IllegalArgumentException.class, () -> new MultipartForm(TYPE, cutInContent));
        assertThrows(IllegalArgumentException.class, () -> new MultipartForm(TYPE, cutInHeaders));
    }

    @Test
    void partWithoutANameIsSkipped() {
        byte[] body = ("--" + BOUNDARY + "\r\nContent-Type: text/plain\r\n\r\nlost\r\n"
                + "--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"id\"\r\n\r\n7\r\n"
                + "--" + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8);

        assertEquals("7", new MultipartForm(TYPE, body).text("id"));
    }
}
