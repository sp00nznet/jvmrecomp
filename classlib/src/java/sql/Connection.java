/* jvmrecomp classlib -- our own java.sql.Connection (MIT). Only what the
 * classlib itself calls is declared; a program calls the rest of a driver's
 * connection by name (the interface dispatch falls back to the class). */
package java.sql;

public interface Connection extends AutoCloseable {
    void close() throws SQLException;
    boolean isClosed() throws SQLException;
}
