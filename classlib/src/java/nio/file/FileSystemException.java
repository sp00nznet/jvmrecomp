/* jvmrecomp classlib -- our own java.nio.file.FileSystemException (MIT). */
package java.nio.file;

import java.io.IOException;

public class FileSystemException extends IOException {
    private final String file, other, reason;
    public FileSystemException(String file) { this(file, null, null); }
    public FileSystemException(String file, String other, String reason) {
        super(file);
        this.file = file; this.other = other; this.reason = reason;
    }
    public String getFile() { return file; }
    public String getOtherFile() { return other; }
    public String getReason() { return reason; }
    public String getMessage() {
        if (other == null && reason == null) return file;
        StringBuilder sb = new StringBuilder();
        if (file != null) sb.append(file);
        if (other != null) sb.append(" -> ").append(other);
        if (reason != null) sb.append(": ").append(reason);
        return sb.toString();
    }
}
