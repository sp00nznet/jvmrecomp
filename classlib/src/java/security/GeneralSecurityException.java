/* jvmrecomp classlib -- our own java.security.GeneralSecurityException (MIT). */
package java.security;

public class GeneralSecurityException extends Exception {
    public GeneralSecurityException() { super(); }
    public GeneralSecurityException(String msg) { super(msg); }
}
