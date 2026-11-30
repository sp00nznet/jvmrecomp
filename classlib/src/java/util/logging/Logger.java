/* jvmrecomp classlib -- our own java.util.logging.Logger (MIT): messages at
 * INFO and above go to stderr as "LEVEL: message"; no handlers. */
package java.util.logging;

public class Logger {
    private final String name;
    protected Logger(String name) { this.name = name; }
    public static Logger getLogger(String name) { return new Logger(name); }
    public String getName() { return name; }
    public void log(Level level, String msg) {
        if (level.intValue() >= Level.INFO.intValue()) System.err.println(level + ": " + msg);
    }
    public void log(Level level, String msg, Throwable t) { log(level, msg + " " + t); }
    public void log(Level level, String msg, Object param) { log(level, msg); }
    public void severe(String msg) { log(Level.SEVERE, msg); }
    public void warning(String msg) { log(Level.WARNING, msg); }
    public void info(String msg) { log(Level.INFO, msg); }
    public void fine(String msg) {}
}
