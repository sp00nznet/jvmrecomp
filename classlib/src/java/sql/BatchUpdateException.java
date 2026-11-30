/* jvmrecomp classlib -- our own java.sql.BatchUpdateException (MIT). */
package java.sql;

public class BatchUpdateException extends SQLException {
    public BatchUpdateException() { super(); }
    public BatchUpdateException(String reason) { super(reason); }
    public BatchUpdateException(String reason, String state) { super(reason, state); }
    public BatchUpdateException(String reason, String state, int code) { super(reason, state, code); }
    public BatchUpdateException(String reason, Throwable cause) { super(reason, cause); }
}
