/* jvmrecomp classlib -- our own java.io.EOFException (MIT). */
package java.io;

public class EOFException extends IOException {
    public EOFException() { super(); }
    public EOFException(String s) { super(s); }
}
