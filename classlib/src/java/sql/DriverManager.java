/* jvmrecomp classlib -- our own java.sql.DriverManager (MIT): drivers
 * register themselves (static init); getConnection asks each in turn.
 * ponytail: no ServiceLoader discovery, no login timeout or log writer. */
package java.sql;

import java.util.ArrayList;
import java.util.Properties;

public class DriverManager {
    private static final ArrayList<Driver> drivers = new ArrayList<>();
    private DriverManager() {}
    public static synchronized void registerDriver(Driver d) {
        if (d == null) throw new NullPointerException();
        if (!drivers.contains(d)) drivers.add(d);
    }
    public static void registerDriver(Driver d, Object action) { registerDriver(d); }
    public static synchronized void deregisterDriver(Driver d) { drivers.remove(d); }
    public static Connection getConnection(String url, Properties info) throws SQLException {
        if (url == null) throw new SQLException("The url cannot be null", "08001");
        ArrayList<Driver> ds;
        synchronized (DriverManager.class) { ds = new ArrayList<>(drivers); }
        SQLException first = null;
        for (Driver d : ds) {
            try {
                Connection c = d.connect(url, info);
                if (c != null) return c;
            } catch (SQLException e) { if (first == null) first = e; }
        }
        if (first != null) throw first;
        throw new SQLException("No suitable driver found for " + url, "08001");
    }
    public static Connection getConnection(String url) throws SQLException { return getConnection(url, new Properties()); }
    public static Connection getConnection(String url, String user, String password) throws SQLException {
        Properties p = new Properties();
        if (user != null) p.put("user", user);
        if (password != null) p.put("password", password);
        return getConnection(url, p);
    }
    public static synchronized Driver getDriver(String url) throws SQLException {
        for (Driver d : drivers) if (d.acceptsURL(url)) return d;
        throw new SQLException("No suitable driver", "08001");
    }
    public static void setLoginTimeout(int s) {}
    public static int getLoginTimeout() { return 0; }
}
