/* jvmrecomp classlib -- our own java.sql.SQLTimeoutException (MIT). */
package java.sql;

public class SQLTimeoutException extends SQLException {
    public SQLTimeoutException() { super(); }
    public SQLTimeoutException(String reason) { super(reason); }
    public SQLTimeoutException(String reason, String state) { super(reason, state); }
    public SQLTimeoutException(String reason, String state, int code) { super(reason, state, code); }
    public SQLTimeoutException(String reason, Throwable cause) { super(reason, cause); }
}
