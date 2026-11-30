/* jvmrecomp classlib -- our own java.time.LocalDateTime (MIT): a date
 * and time from epoch milliseconds in a zone (java.util.Calendar does the
 * calendar arithmetic). */
package java.time;

import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.Calendar;
import java.util.TimeZone;

public final class LocalDateTime implements Temporal, Comparable<LocalDateTime> {
    final int year, month, day, hour, minute, second, nano;
    final long localMillis;               /* epoch millis as if this were UTC */
    private LocalDateTime(long localMillis, int nanoOfMilli) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.setTimeInMillis(localMillis);
        this.localMillis = localMillis;
        year = c.get(Calendar.YEAR); month = c.get(Calendar.MONTH) + 1; day = c.get(Calendar.DAY_OF_MONTH);
        hour = c.get(Calendar.HOUR_OF_DAY); minute = c.get(Calendar.MINUTE); second = c.get(Calendar.SECOND);
        nano = c.get(Calendar.MILLISECOND) * 1000000 + nanoOfMilli;
    }
    public static LocalDateTime now() { return ofInstant(Instant.now(), ZoneId.systemDefault()); }
    public static LocalDateTime ofInstant(Instant i, ZoneId z) {
        return new LocalDateTime(i.toEpochMilli() + z.offsetMillis, i.getNano() % 1000000);
    }
    public static LocalDateTime of(int y, int mo, int d, int h, int mi) { return of(y, mo, d, h, mi, 0); }
    public static LocalDateTime of(int y, int mo, int d, int h, int mi, int s) {
        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.set(y, mo - 1, d, h, mi, s);
        c.set(Calendar.MILLISECOND, 0);
        return new LocalDateTime(c.getTimeInMillis(), 0);
    }
    public int getYear() { return year; }
    public int getMonthValue() { return month; }
    public int getDayOfMonth() { return day; }
    public int getHour() { return hour; }
    public int getMinute() { return minute; }
    public int getSecond() { return second; }
    public int getNano() { return nano; }
    public long epochNanos() { return localMillis * 1000000L + nano % 1000000; }
    public LocalDateTime plusSeconds(long s) { return new LocalDateTime(localMillis + s * 1000, nano % 1000000); }
    public LocalDateTime plusMinutes(long m) { return plusSeconds(m * 60); }
    public LocalDateTime plusHours(long h) { return plusSeconds(h * 3600); }
    public LocalDateTime plusDays(long d) { return plusSeconds(d * 86400); }
    public boolean isBefore(LocalDateTime o) { return compareTo(o) < 0; }
    public boolean isAfter(LocalDateTime o) { return compareTo(o) > 0; }
    public String format(DateTimeFormatter f) { return f.format(this); }
    public int compareTo(LocalDateTime o) { return Long.compare(epochNanos(), o.epochNanos()); }
    public boolean equals(Object o) { return o instanceof LocalDateTime l && l.epochNanos() == epochNanos(); }
    public int hashCode() { return Long.hashCode(epochNanos()); }
    private static String two(int v) { return v < 10 ? "0" + v : Integer.toString(v); }
    public String toString() {
        String s = year + "-" + two(month) + "-" + two(day) + "T" + two(hour) + ":" + two(minute);
        if (second != 0 || nano != 0) s += ":" + two(second);
        if (nano != 0) { String n = Integer.toString(nano / 1000000 + 1000).substring(1); s += "." + n; }
        return s;
    }
}
