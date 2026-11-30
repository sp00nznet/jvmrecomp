/* jvmrecomp classlib -- our own java.sql.Timestamp (MIT): a Date with nanoseconds.
 * ponytail: toString/valueOf in UTC (the classlib's default zone). */
package java.sql;

public class Timestamp extends java.util.Date {
    private int nanos;
    public Timestamp(long time) {
        super((time / 1000) * 1000);
        nanos = (int) ((time % 1000) * 1000000);
        if (nanos < 0) { nanos += 1000000000; super.setTime(((time / 1000) - 1) * 1000); }
    }
    public long getTime() { return super.getTime() + nanos / 1000000; }
    public void setTime(long time) {
        super.setTime((time / 1000) * 1000);
        nanos = (int) ((time % 1000) * 1000000);
        if (nanos < 0) { nanos += 1000000000; super.setTime(((time / 1000) - 1) * 1000); }
    }
    public int getNanos() { return nanos; }
    public void setNanos(int n) {
        if (n < 0 || n > 999999999) throw new IllegalArgumentException("nanos > 999999999 or < 0");
        nanos = n;
    }
    public String toString() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(super.getTime());
        String n = String.valueOf(1000000000 + nanos).substring(1);
        int e = n.length();
        while (e > 1 && n.charAt(e - 1) == '0') e--;
        return String.format("%04d-%02d-%02d %02d:%02d:%02d.%s", c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH) + 1,
            c.get(java.util.Calendar.DAY_OF_MONTH), c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE),
            c.get(java.util.Calendar.SECOND), n.substring(0, e));
    }
    public static Timestamp valueOf(String s) {
        String[] dt = s.trim().split(" ");
        String[] d = dt[0].split("-"), t = dt[1].split(":");
        java.util.Calendar c = java.util.Calendar.getInstance();
        String[] sec = t[2].split("\\.");
        c.set(Integer.parseInt(d[0]), Integer.parseInt(d[1]) - 1, Integer.parseInt(d[2]), Integer.parseInt(t[0]), Integer.parseInt(t[1]), Integer.parseInt(sec[0]));
        c.set(java.util.Calendar.MILLISECOND, 0);
        Timestamp r = new Timestamp(c.getTimeInMillis());
        if (sec.length > 1) {
            String f = (sec[1] + "000000000").substring(0, 9);
            r.setNanos(Integer.parseInt(f));
        }
        return r;
    }
    public boolean equals(Object o) { return o instanceof Timestamp t && t.getTime() == getTime() && t.nanos == nanos; }
    public int hashCode() { return super.hashCode(); }
}
