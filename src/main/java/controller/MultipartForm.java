package controller;

// Reads a form that was sent with a file upload (HW8 feature i).
// A browser sends such a form as "multipart/form-data": the fields and the
// file's bytes in one body, separated by a boundary line. This class splits
// that body back into its fields without using a library.
// Stub: implemented in a later commit.
public class MultipartForm {

    // contentType is the request's Content-Type header and body is the raw
    // request body. Throws IllegalArgumentException if the request is not a
    // multipart form or the body is not put together correctly.
    public MultipartForm(String contentType, byte[] body) {
    }

    // The bytes of the uploaded file in this field. Null if the form has no
    // such field. Empty if the user did not choose a file.
    public byte[] file(String name) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // The name the file had on the user's computer, or null if there is none
    public String filename(String name) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    // The text of an ordinary field, or null if the form has no such field
    public String text(String name) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
