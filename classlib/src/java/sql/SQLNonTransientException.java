/* jvmrecomp classlib -- our own java.sql.SQLNonTransientException (MIT). */
package java.sql;

public class SQLNonTransientException extends SQLException {
    public SQLNonTransientException() { super(); }
    public SQLNonTransientException(String reason) { super(reason); }
    public SQLNonTransientException(String reason, String state) { super(reason, state); }
    public SQLNonTransientException(String reason, String state, int code) { super(reason, state, code); }
    public SQLNonTransientException(String reason, Throwable cause) { super(reason, cause); }
}
