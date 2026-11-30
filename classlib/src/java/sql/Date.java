/* jvmrecomp classlib -- our own java.sql.Date (MIT).
 * ponytail: toString/valueOf in UTC (the classlib's default zone). */
package java.sql;

public class Date extends java.util.Date {
    public Date(long date) { super(date); }
    public String toString() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(getTime());
        return String.format("%04d-%02d-%02d", c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1, c.get(java.util.Calendar.DAY_OF_MONTH));
    }
    public static Date valueOf(String s) {
        String[] d = s.split("-");
        if (d.length != 3) throw new IllegalArgumentException();
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.set(Integer.parseInt(d[0]), Integer.parseInt(d[1]) - 1, Integer.parseInt(d[2]), 0, 0, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return new Date(c.getTimeInMillis());
    }
}
