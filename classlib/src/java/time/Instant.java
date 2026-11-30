/* jvmrecomp classlib -- our own java.time.Instant (MIT). */
package java.time;

import java.time.temporal.Temporal;

public final class Instant implements Temporal, Comparable<Instant> {
    public static final Instant EPOCH = new Instant(0, 0);
    final long seconds;
    final int nanos;
    private Instant(long s, int n) { seconds = s; nanos = n; }
    public static Instant now() {
        long ms = System.currentTimeMillis();
        return new Instant(Math.floorDiv(ms, 1000L), (int) Math.floorMod(ms, 1000L) * 1000000);
    }
    public static Instant ofEpochMilli(long ms) { return new Instant(Math.floorDiv(ms, 1000L), (int) Math.floorMod(ms, 1000L) * 1000000); }
    public static Instant ofEpochSecond(long s) { return new Instant(s, 0); }
    public static Instant ofEpochSecond(long s, long adj) {
        return new Instant(s + Math.floorDiv(adj, 1000000000L), (int) Math.floorMod(adj, 1000000000L));
    }
    public long getEpochSecond() { return seconds; }
    public int getNano() { return nanos; }
    public long toEpochMilli() { return seconds * 1000 + nanos / 1000000; }
    public long epochNanos() { return seconds * 1000000000L + nanos; }
    public Instant plusMillis(long ms) { return ofEpochMilli(toEpochMilli() + ms); }
    public Instant plusSeconds(long s) { return new Instant(seconds + s, nanos); }
    public boolean isBefore(Instant o) { return compareTo(o) < 0; }
    public boolean isAfter(Instant o) { return compareTo(o) > 0; }
    public int compareTo(Instant o) { int c = Long.compare(seconds, o.seconds); return c != 0 ? c : Integer.compare(nanos, o.nanos); }
    public boolean equals(Object o) { return o instanceof Instant i && i.seconds == seconds && i.nanos == nanos; }
    public int hashCode() { return Long.hashCode(seconds) * 51 + nanos; }
    public String toString() { return LocalDateTime.ofInstant(this, new ZoneId("UTC", 0)).toString() + "Z"; }
}
