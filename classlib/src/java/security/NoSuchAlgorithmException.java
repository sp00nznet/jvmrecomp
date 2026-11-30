/* jvmrecomp classlib -- our own java.security.NoSuchAlgorithmException (MIT). */
package java.security;

public class NoSuchAlgorithmException extends GeneralSecurityException {
    public NoSuchAlgorithmException() { super(); }
    public NoSuchAlgorithmException(String msg) { super(msg); }
}
