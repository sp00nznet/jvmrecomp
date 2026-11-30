/* jvmrecomp classlib -- our own java.sql.Time (MIT).
 * ponytail: toString/valueOf in UTC (the classlib's default zone). */
package java.sql;

public class Time extends java.util.Date {
    public Time(long time) { super(time); }
    public String toString() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(getTime());
        return String.format("%02d:%02d:%02d", c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE), c.get(java.util.Calendar.SECOND));
    }
    public static Time valueOf(String s) {
        String[] t = s.split(":");
        if (t.length != 3) throw new IllegalArgumentException();
        return new Time(((Integer.parseInt(t[0]) * 60L + Integer.parseInt(t[1])) * 60 + Integer.parseInt(t[2])) * 1000);
    }
}
