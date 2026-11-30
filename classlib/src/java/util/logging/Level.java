/* jvmrecomp classlib -- our own java.util.logging.Level (MIT). */
package java.util.logging;

public class Level {
    public static final Level SEVERE = new Level("SEVERE", 1000);
    public static final Level WARNING = new Level("WARNING", 900);
    public static final Level INFO = new Level("INFO", 800);
    public static final Level FINE = new Level("FINE", 500);
    private final String name;
    private final int value;
    protected Level(String name, int value) { this.name = name; this.value = value; }
    public String getName() { return name; }
    public int intValue() { return value; }
    public String toString() { return name; }
}
