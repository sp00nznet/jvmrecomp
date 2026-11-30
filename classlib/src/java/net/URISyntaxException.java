/* jvmrecomp classlib -- our own java.net.URISyntaxException (MIT). */
package java.net;

public class URISyntaxException extends Exception {
    public URISyntaxException(String input, String reason) { super(reason + ": " + input); }
}
