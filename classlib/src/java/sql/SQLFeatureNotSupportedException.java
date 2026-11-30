/* jvmrecomp classlib -- our own java.sql.SQLFeatureNotSupportedException (MIT). */
package java.sql;

public class SQLFeatureNotSupportedException extends SQLException {
    public SQLFeatureNotSupportedException() { super(); }
    public SQLFeatureNotSupportedException(String reason) { super(reason); }
    public SQLFeatureNotSupportedException(String reason, String state) { super(reason, state); }
    public SQLFeatureNotSupportedException(String reason, String state, int code) { super(reason, state, code); }
    public SQLFeatureNotSupportedException(String reason, Throwable cause) { super(reason, cause); }
}
