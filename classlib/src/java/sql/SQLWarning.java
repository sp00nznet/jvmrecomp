/* jvmrecomp classlib -- our own java.sql.SQLWarning (MIT). */
package java.sql;

public class SQLWarning extends SQLException {
    public SQLWarning() { super(); }
    public SQLWarning(String reason) { super(reason); }
    public SQLWarning(String reason, String state) { super(reason, state); }
    public SQLWarning(String reason, String state, int code) { super(reason, state, code); }
    public SQLWarning(String reason, Throwable cause) { super(reason, cause); }
}
