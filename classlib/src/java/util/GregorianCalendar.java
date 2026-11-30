/* jvmrecomp classlib -- our own java.util.GregorianCalendar (MIT). */
package java.util;

public class GregorianCalendar extends Calendar {
    public GregorianCalendar() { super(TimeZone.getDefault()); }
    public GregorianCalendar(TimeZone z) { super(z); }
}
