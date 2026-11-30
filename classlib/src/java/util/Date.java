/* jvmrecomp classlib -- our own java.util.Date (MIT). */
package java.util;

public class Date implements Comparable<Date> {
    private long t;
    public Date() { t = System.currentTimeMillis(); }
    public Date(long t) { this.t = t; }
    public long getTime() { return t; }
    public void setTime(long t) { this.t = t; }
    public boolean before(Date d) { return t < d.t; }
    public boolean after(Date d) { return t > d.t; }
    public int compareTo(Date d) { return Long.compare(t, d.t); }
    public boolean equals(Object o) { return o instanceof Date d && d.t == t; }
    public int hashCode() { return (int) t ^ (int) (t >> 32); }

    private static final String[] DAYS = { "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };
    private static final String[] MONTHS = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec" };

    /* "EEE MMM dd HH:mm:ss zzz yyyy" in the default zone */
    public String toString() {
        Calendar c = Calendar.getInstance();
        c.setTime(this);
        return DAYS[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + MONTHS[c.get(Calendar.MONTH)] + " "
            + two(c.get(Calendar.DAY_OF_MONTH)) + " " + two(c.get(Calendar.HOUR_OF_DAY)) + ":"
            + two(c.get(Calendar.MINUTE)) + ":" + two(c.get(Calendar.SECOND)) + " "
            + c.getTimeZone().getID() + " " + c.get(Calendar.YEAR);
    }
    private static String two(int v) { return v < 10 ? "0" + v : String.valueOf(v); }
}
