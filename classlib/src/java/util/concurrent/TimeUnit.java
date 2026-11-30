/* jvmrecomp classlib -- our own java.util.concurrent.TimeUnit (MIT). */
package java.util.concurrent;

public enum TimeUnit {
    NANOSECONDS(1L), MICROSECONDS(1000L), MILLISECONDS(1000000L), SECONDS(1000000000L),
    MINUTES(60000000000L), HOURS(3600000000000L), DAYS(86400000000000L);

    private final long nanos;
    TimeUnit(long nanos) { this.nanos = nanos; }

    private long to(long d, long unit) {
        if (nanos >= unit) {
            long r = nanos / unit;
            if (d > Long.MAX_VALUE / r) return Long.MAX_VALUE;
            if (d < -(Long.MAX_VALUE / r)) return Long.MIN_VALUE;
            return d * r;
        }
        return d / (unit / nanos);
    }
    public long toNanos(long d) { return to(d, 1L); }
    public long toMicros(long d) { return to(d, 1000L); }
    public long toMillis(long d) { return to(d, 1000000L); }
    public long toSeconds(long d) { return to(d, 1000000000L); }
    public long toMinutes(long d) { return to(d, 60000000000L); }
    public long toHours(long d) { return to(d, 3600000000000L); }
    public long toDays(long d) { return to(d, 86400000000000L); }
    public long convert(long d, TimeUnit src) { return src.to(d, nanos); }
    public void sleep(long d) throws InterruptedException {
        if (d > 0) { long ms = toMillis(d); Thread.sleep(ms == 0 ? 1 : ms); }
    }
}
