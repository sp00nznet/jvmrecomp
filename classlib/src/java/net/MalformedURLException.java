/* jvmrecomp classlib -- our own java.net.MalformedURLException (MIT). */
package java.net;

public class MalformedURLException extends java.io.IOException {
    public MalformedURLException() { super(); }
    public MalformedURLException(String msg) { super(msg); }
}
