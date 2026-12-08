package controller;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Reads a form that was sent with a file upload (HW8 feature i).
// A browser sends such a form as "multipart/form-data": the fields and the
// file's bytes in one body, separated by a boundary line. This class splits
// that body back into its fields without using a library.
public class MultipartForm {

    private static final Pattern BOUNDARY =
            Pattern.compile("boundary=(?:\"([^\"]+)\"|([^;\\s]+))");
    private static final Pattern NAME = Pattern.compile("[; ]name=\"([^\"]*)\"");
    private static final Pattern FILENAME = Pattern.compile("[; ]filename=\"([^\"]*)\"");

    private static final byte[] LINE_END = {'\r', '\n'};
    private static final byte[] HEADERS_END = {'\r', '\n', '\r', '\n'};

    // One field of the form: its content, and its file name if it is a file
    private record Part(String filename, byte[] data) {
    }

    private final Map<String, Part> parts = new LinkedHashMap<>();

    // contentType is the request's Content-Type header and body is the raw
    // request body. Throws IllegalArgumentException if the request is not a
    // multipart form or the body is not put together correctly.
    public MultipartForm(String contentType, byte[] body) {
        if (contentType == null
                || !contentType.toLowerCase().startsWith("multipart/form-data")) {
            throw new IllegalArgumentException("Not a file upload form");
        }
        Matcher boundary = BOUNDARY.matcher(contentType);
        if (!boundary.find() || body == null) {
            throw new IllegalArgumentException("The upload could not be read");
        }
        String marker = boundary.group(1) != null ? boundary.group(1) : boundary.group(2);
        split(body, ("--" + marker).getBytes(StandardCharsets.ISO_8859_1));
    }

    // The bytes of the uploaded file in this field. Null if the form has no
    // such field. Empty if the user did not choose a file.
    public byte[] file(String name) {
        Part part = parts.get(name);
        return part == null ? null : part.data();
    }

    // The name the file had on the user's computer, or null if there is none
    public String filename(String name) {
        Part part = parts.get(name);
        return part == null ? null : part.filename();
    }

    // The text of an ordinary field, or null if the form has no such field
    public String text(String name) {
        Part part = parts.get(name);
        return part == null ? null : new String(part.data(), StandardCharsets.UTF_8);
    }

    // Walks through the body one part at a time. Each part is
    //   --boundary CRLF headers CRLF CRLF content CRLF
    // and the body ends with --boundary--
    private void split(byte[] body, byte[] delimiter) {
        int position = indexOf(body, delimiter, 0);
        if (position < 0) {
            throw new IllegalArgumentException("The upload could not be read");
        }
        while (true) {
            position += delimiter.length;
            if (startsWith(body, position, new byte[]{'-', '-'})) {
                return; // the closing boundary
            }
            int headersStart = position + LINE_END.length;
            int headersEnd = indexOf(body, HEADERS_END, position);
            int contentStart = headersEnd + HEADERS_END.length;
            int next = headersEnd < 0 ? -1 : indexOf(body, delimiter, contentStart);
            if (!startsWith(body, position, LINE_END) || next < 0) {
                throw new IllegalArgumentException("The upload could not be read");
            }
            String headers = new String(body, headersStart, headersEnd - headersStart,
                    StandardCharsets.UTF_8);
            // The content ends just before the CRLF that comes before the next boundary
            int contentEnd = Math.max(contentStart, next - LINE_END.length);
            add(headers, Arrays.copyOfRange(body, contentStart, contentEnd));
            position = next;
        }
    }

    private void add(String headers, byte[] data) {
        for (String line : headers.split("\r\n")) {
            if (line.toLowerCase().startsWith("content-disposition:")) {
                Matcher name = NAME.matcher(line);
                Matcher filename = FILENAME.matcher(line);
                if (name.find()) {
                    parts.put(name.group(1), new Part(filename.find() ? filename.group(1) : null, data));
                }
            }
        }
    }

    private static boolean startsWith(byte[] data, int from, byte[] prefix) {
        return indexOf(data, prefix, from) == from;
    }

    // Position of the first copy of target at or after from, or -1
    private static int indexOf(byte[] data, byte[] target, int from) {
        for (int i = Math.max(from, 0); i <= data.length - target.length; i++) {
            int j = 0;
            while (j < target.length && data[i + j] == target[j]) {
                j++;
            }
            if (j == target.length) {
                return i;
            }
        }
        return -1;
    }
}
