/* jvmrecomp classlib -- our own java.util.TimeZone (MIT). */
package java.util;

/* ponytail: fixed offsets only (UTC, GMT, GMT+hh:mm); no DST rules. The
 * default zone is UTC. */
public class TimeZone {
    private final String id;
    private final int offset;
    private TimeZone(String id, int offset) { this.id = id; this.offset = offset; }

    public static TimeZone getDefault() { return new TimeZone("UTC", 0); }
    public static TimeZone getTimeZone(String id) {
        if (id.startsWith("GMT") && id.length() > 3) {
            int sign = id.charAt(3) == '-' ? -1 : 1;
            String[] hm = id.substring(4).split(":");
            int h = Integer.parseInt(hm[0]), m = hm.length > 1 ? Integer.parseInt(hm[1]) : 0;
            return new TimeZone(id, sign * (h * 3600000 + m * 60000));
        }
        return new TimeZone(id.equals("UTC") || id.equals("GMT") ? id : "GMT", 0);
    }
    public String getID() { return id; }
    public int getRawOffset() { return offset; }
    public int getOffset(long date) { return offset; }
    public String getDisplayName() { return id; }
}
