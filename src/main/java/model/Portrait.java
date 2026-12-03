package model;

// An agent's portrait image as stored on disk (HW8 feature i):
// the image bytes and the type the browser needs to display it.
public class Portrait {

    private final byte[] data;
    private final String contentType;

    public Portrait(byte[] data, String contentType) {
        this.data = data;
        this.contentType = contentType;
    }

    public byte[] getData() {
        return data;
    }

    // "image/png", "image/jpeg" or "image/gif"
    public String getContentType() {
        return contentType;
    }
}
