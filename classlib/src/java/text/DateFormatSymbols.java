/* jvmrecomp classlib -- our own java.text.DateFormatSymbols (MIT).
 * ponytail: English names for every locale; no zone names. */
package java.text;

import java.util.Locale;

public class DateFormatSymbols implements Cloneable {
    private String[] eras = { "BC", "AD" };
    private String[] months = { "January", "February", "March", "April", "May", "June", "July", "August",
                                "September", "October", "November", "December", "" };
    private String[] shortMonths = { "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec", "" };
    private String[] weekdays = { "", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday" };
    private String[] shortWeekdays = { "", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };
    private String[] ampm = { "AM", "PM" };
    private String[][] zones = new String[0][];

    public DateFormatSymbols() {}
    public DateFormatSymbols(Locale locale) {}
    public static DateFormatSymbols getInstance() { return new DateFormatSymbols(); }
    public static DateFormatSymbols getInstance(Locale locale) { return new DateFormatSymbols(locale); }

    public String[] getEras() { return eras.clone(); }
    public void setEras(String[] v) { eras = v.clone(); }
    public String[] getMonths() { return months.clone(); }
    public void setMonths(String[] v) { months = v.clone(); }
    public String[] getShortMonths() { return shortMonths.clone(); }
    public void setShortMonths(String[] v) { shortMonths = v.clone(); }
    public String[] getWeekdays() { return weekdays.clone(); }
    public void setWeekdays(String[] v) { weekdays = v.clone(); }
    public String[] getShortWeekdays() { return shortWeekdays.clone(); }
    public void setShortWeekdays(String[] v) { shortWeekdays = v.clone(); }
    public String[] getAmPmStrings() { return ampm.clone(); }
    public void setAmPmStrings(String[] v) { ampm = v.clone(); }
    public String[][] getZoneStrings() { return zones.clone(); }
    public void setZoneStrings(String[][] v) { zones = v.clone(); }
    public String getLocalPatternChars() { return "GyMdkHmsSEDFwWahKzZYuXL"; }
    public Object clone() {
        try { return super.clone(); } catch (CloneNotSupportedException e) { throw new InternalError(e); }
    }
}
