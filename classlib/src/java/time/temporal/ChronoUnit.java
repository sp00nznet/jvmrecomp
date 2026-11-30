/* jvmrecomp classlib -- our own java.time.temporal.ChronoUnit (MIT). */
package java.time.temporal;

public enum ChronoUnit implements TemporalUnit {
    NANOS(1L), MICROS(1000L), MILLIS(1000000L), SECONDS(1000000000L), MINUTES(60000000000L),
    HOURS(3600000000000L), HALF_DAYS(43200000000000L), DAYS(86400000000000L), WEEKS(604800000000000L);
    private final long nanos;
    ChronoUnit(long nanos) { this.nanos = nanos; }
    public long between(Temporal a, Temporal b) { return (b.epochNanos() - a.epochNanos()) / nanos; }
}
