/* jvmrecomp classlib -- our own java.text.DateFormat (MIT): the base of SimpleDateFormat. */
package java.text;

import java.util.Date;

public abstract class DateFormat {
    public abstract String format(Date date);
    public static final int FULL = 0, LONG = 1, MEDIUM = 2, SHORT = 3, DEFAULT = MEDIUM;
    /* en_US patterns, as the JDK's CLDR data gives them */
    private static String datePattern(int style) {
        switch (style) {
            case FULL: return "EEEE, MMMM d, y";
            case LONG: return "MMMM d, y";
            case MEDIUM: return "MMM d, y";
            case SHORT: return "M/d/yy";
            default: throw new IllegalArgumentException("Illegal date style " + style);
        }
    }
    private static String timePattern(int style) {
        switch (style) {
            case FULL: return "h:mm:ss\u202fa zzzz";
            case LONG: return "h:mm:ss\u202fa z";
            case MEDIUM: return "h:mm:ss\u202fa";
            case SHORT: return "h:mm\u202fa";
            default: throw new IllegalArgumentException("Illegal time style " + style);
        }
    }
    public static DateFormat getDateInstance(int style, java.util.Locale l) { return new SimpleDateFormat(datePattern(style)); }
    public static DateFormat getDateInstance(int style) { return getDateInstance(style, null); }
    public static DateFormat getDateInstance() { return getDateInstance(DEFAULT, null); }
    public static DateFormat getTimeInstance(int style, java.util.Locale l) { return new SimpleDateFormat(timePattern(style)); }
    public static DateFormat getTimeInstance(int style) { return getTimeInstance(style, null); }
    public static DateFormat getTimeInstance() { return getTimeInstance(DEFAULT, null); }
    public static DateFormat getDateTimeInstance(int ds, int ts, java.util.Locale l) {
        return new SimpleDateFormat(datePattern(ds) + ", " + timePattern(ts));
    }
    public static DateFormat getDateTimeInstance(int ds, int ts) { return getDateTimeInstance(ds, ts, null); }
    public static DateFormat getDateTimeInstance() { return getDateTimeInstance(DEFAULT, DEFAULT, null); }
    public static DateFormat getInstance() { return getDateTimeInstance(SHORT, SHORT, null); }
}
