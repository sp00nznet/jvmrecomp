/* jvmrecomp classlib -- our own java.sql.SQLException (MIT). */
package java.sql;

public class SQLException extends Exception {
    private final String state;
    private final int code;
    private SQLException next;
    public SQLException() { this(null, null, 0); }
    public SQLException(String reason) { this(reason, null, 0); }
    public SQLException(String reason, String state) { this(reason, state, 0); }
    public SQLException(String reason, String state, int code) { super(reason); this.state = state; this.code = code; }
    public SQLException(Throwable cause) { super(cause); state = null; code = 0; }
    public SQLException(String reason, Throwable cause) { super(reason, cause); state = null; code = 0; }
    public SQLException(String reason, String state, Throwable cause) { super(reason, cause); this.state = state; code = 0; }
    public SQLException(String reason, String state, int code, Throwable cause) { super(reason, cause); this.state = state; this.code = code; }
    public String getSQLState() { return state; }
    public int getErrorCode() { return code; }
    public SQLException getNextException() { return next; }
    public void setNextException(SQLException e) { next = e; }
}
