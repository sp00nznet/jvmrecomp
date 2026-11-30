/* jvmrecomp classlib -- our own java.util.GregorianCalendar (MIT). */
package java.util;

public class GregorianCalendar extends Calendar {
    public GregorianCalendar() { super(TimeZone.getDefault()); }
    public GregorianCalendar(TimeZone z) { super(z); }
    public GregorianCalendar(Locale l) { super(TimeZone.getDefault()); }
    public GregorianCalendar(TimeZone z, Locale l) { super(z); }
    public GregorianCalendar(int year, int month, int day) { this(year, month, day, 0, 0, 0); }
    public GregorianCalendar(int year, int month, int day, int hour, int minute) { this(year, month, day, hour, minute, 0); }
    public GregorianCalendar(int year, int month, int day, int hour, int minute, int second) {
        super(TimeZone.getDefault());
        set(year, month, day, hour, minute, second);
        set(MILLISECOND, 0);
    }
}
