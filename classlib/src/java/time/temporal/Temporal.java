/* jvmrecomp classlib -- our own java.time.temporal.Temporal (MIT): what
 * Duration.between and ChronoUnit.between need. */
package java.time.temporal;

public interface Temporal {
    /* nanoseconds since the epoch (our own; LocalDateTime counts in its zone) */
    long epochNanos();
}
