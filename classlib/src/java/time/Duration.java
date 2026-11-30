/* jvmrecomp classlib -- our own java.time.Duration (MIT). */
package java.time;

import java.time.temporal.Temporal;

public final class Duration implements Comparable<Duration> {
    public static final Duration ZERO = new Duration(0);
    private final long nanos;
    private Duration(long nanos) { this.nanos = nanos; }
    public static Duration between(Temporal a, Temporal b) { return new Duration(b.epochNanos() - a.epochNanos()); }
    public static Duration ofNanos(long n) { return new Duration(n); }
    public static Duration ofMillis(long ms) { return new Duration(ms * 1000000L); }
    public static Duration ofSeconds(long s) { return new Duration(s * 1000000000L); }
    public static Duration ofMinutes(long m) { return new Duration(m * 60000000000L); }
    public static Duration ofHours(long h) { return new Duration(h * 3600000000000L); }
    public static Duration ofDays(long d) { return new Duration(d * 86400000000000L); }
    public long toNanos() { return nanos; }
    public long toMillis() { return nanos / 1000000L; }
    public long getSeconds() { return Math.floorDiv(nanos, 1000000000L); }
    public long toSeconds() { return getSeconds(); }
    public long toMinutes() { return nanos / 60000000000L; }
    public long toHours() { return nanos / 3600000000000L; }
    public long toDays() { return nanos / 86400000000000L; }
    public boolean isNegative() { return nanos < 0; }
    public boolean isZero() { return nanos == 0; }
    public Duration plus(Duration d) { return new Duration(nanos + d.nanos); }
    public Duration minus(Duration d) { return new Duration(nanos - d.nanos); }
    public int compareTo(Duration o) { return Long.compare(nanos, o.nanos); }
    public boolean equals(Object o) { return o instanceof Duration d && d.nanos == nanos; }
    public int hashCode() { return Long.hashCode(nanos); }
    public String toString() { return "PT" + (nanos / 1e9) + "S"; }
}
