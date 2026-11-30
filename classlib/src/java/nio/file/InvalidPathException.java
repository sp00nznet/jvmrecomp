/* jvmrecomp classlib -- our own java.nio.file.InvalidPathException (MIT). */
package java.nio.file;

public class InvalidPathException extends IllegalArgumentException {
    public InvalidPathException(String input, String reason) { super(reason + ": " + input); }
}
