/* jvmrecomp classlib -- our own java.util.Calendar (MIT). */
package java.util;

/* The proleptic Gregorian calendar over a fixed-offset zone. */
public class Calendar {
    public static final int ERA = 0, YEAR = 1, MONTH = 2, WEEK_OF_YEAR = 3, WEEK_OF_MONTH = 4,
        DATE = 5, DAY_OF_MONTH = 5, DAY_OF_YEAR = 6, DAY_OF_WEEK = 7, DAY_OF_WEEK_IN_MONTH = 8,
        AM_PM = 9, HOUR = 10, HOUR_OF_DAY = 11, MINUTE = 12, SECOND = 13, MILLISECOND = 14,
        ZONE_OFFSET = 15, DST_OFFSET = 16;
    public static final int SUNDAY = 1, JANUARY = 0;

    private long millis;
    private TimeZone zone;
    private final int[] f = new int[17];

    protected Calendar(TimeZone z) { zone = z; setTimeInMillis(System.currentTimeMillis()); }

    public static Calendar getInstance() { return new Calendar(TimeZone.getDefault()); }
    public static Calendar getInstance(TimeZone z) { return new Calendar(z); }
    public static Calendar getInstance(Locale l) { return new Calendar(TimeZone.getDefault()); }

    public TimeZone getTimeZone() { return zone; }
    public void setTimeZone(TimeZone z) { zone = z; setTimeInMillis(millis); }
    public long getTimeInMillis() { return millis; }
    public Date getTime() { return new Date(millis); }
    public void setTime(Date d) { setTimeInMillis(d.getTime()); }
    public int get(int field) { return f[field]; }

    public void setTimeInMillis(long t) {
        millis = t;
        long local = t + zone.getOffset(t);
        long days = Math.floorDiv(local, 86400000L);
        long ms = local - days * 86400000L;
        // civil date from days since 1970-01-01 (Howard Hinnant's algorithm)
        long z = days + 719468, era = Math.floorDiv(z, 146097);
        long doe = z - era * 146097;
        long yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
        long y = yoe + era * 400, doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        long mp = (5 * doy + 2) / 153, d = doy - (153 * mp + 2) / 5 + 1, m = mp < 10 ? mp + 3 : mp - 9;
        if (m <= 2) y++;
        f[ERA] = 1;
        f[YEAR] = (int) y;
        f[MONTH] = (int) m - 1;
        f[DAY_OF_MONTH] = (int) d;
        f[DAY_OF_WEEK] = (int) (Math.floorMod(days + 4, 7L) + 1);
        f[DAY_OF_YEAR] = (int) (days - daysFrom(y, 1, 1) + 1);
        f[HOUR_OF_DAY] = (int) (ms / 3600000);
        f[HOUR] = f[HOUR_OF_DAY] % 12;
        f[AM_PM] = f[HOUR_OF_DAY] >= 12 ? 1 : 0;
        f[MINUTE] = (int) (ms / 60000 % 60);
        f[SECOND] = (int) (ms / 1000 % 60);
        f[MILLISECOND] = (int) (ms % 1000);
        f[ZONE_OFFSET] = zone.getRawOffset();
        f[DST_OFFSET] = 0;
    }

    /* days since 1970-01-01 of a civil date */
    static long daysFrom(long y, long m, long d) {
        y -= m <= 2 ? 1 : 0;
        long era = Math.floorDiv(y, 400L), yoe = y - era * 400;
        long doy = (153 * (m > 2 ? m - 3 : m + 9) + 2) / 5 + d - 1;
        long doe = yoe * 365 + yoe / 4 - yoe / 100 + doy;
        return era * 146097 + doe - 719468;
    }

    public void set(int field, int value) {
        f[field] = value;
        if (field == HOUR) f[HOUR_OF_DAY] = value + 12 * f[AM_PM];
        recompute();
    }
    public void set(int y, int m, int d) { f[YEAR] = y; f[MONTH] = m; f[DAY_OF_MONTH] = d; recompute(); }
    public void set(int y, int m, int d, int h, int min, int s) {
        f[YEAR] = y; f[MONTH] = m; f[DAY_OF_MONTH] = d; f[HOUR_OF_DAY] = h; f[MINUTE] = min; f[SECOND] = s;
        recompute();
    }
    public void add(int field, int amount) {
        if (field == YEAR) f[YEAR] += amount;
        else if (field == MONTH) { int m = f[MONTH] + amount; f[YEAR] += Math.floorDiv(m, 12); f[MONTH] = Math.floorMod(m, 12); }
        else { setTimeInMillis(millis + amount * unit(field)); return; }
        recompute();
    }
    private static long unit(int field) {
        switch (field) {
            case DAY_OF_MONTH: case DAY_OF_YEAR: case DAY_OF_WEEK: return 86400000L;
            case HOUR: case HOUR_OF_DAY: return 3600000L;
            case MINUTE: return 60000L;
            case SECOND: return 1000L;
            default: return 1L;
        }
    }
    private void recompute() {
        long days = daysFrom(f[YEAR], f[MONTH] + 1, 1) + f[DAY_OF_MONTH] - 1;
        long local = days * 86400000L + f[HOUR_OF_DAY] * 3600000L + f[MINUTE] * 60000L + f[SECOND] * 1000L + f[MILLISECOND];
        setTimeInMillis(local - zone.getRawOffset());
    }
    public static Calendar getInstance(TimeZone z, Locale l) { return new GregorianCalendar(z); }
}
