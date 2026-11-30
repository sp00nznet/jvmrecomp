/* jvmrecomp classlib -- our own java.time.ZoneId (MIT). ponytail: the
 * system zone is the one java.util.TimeZone reports; no zone rules. */
package java.time;

public class ZoneId {
    final String id;
    final long offsetMillis;
    ZoneId(String id, long off) { this.id = id; this.offsetMillis = off; }
    public static ZoneId systemDefault() {
        java.util.TimeZone z = java.util.TimeZone.getDefault();
        return new ZoneId(z.getID(), z.getRawOffset());
    }
    public static ZoneId of(String id) { return id.equals("UTC") || id.equals("Z") ? new ZoneId(id, 0) : systemDefault(); }
    public String getId() { return id; }
    public String toString() { return id; }
}
