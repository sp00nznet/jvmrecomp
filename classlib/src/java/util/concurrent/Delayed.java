/* jvmrecomp classlib -- our own java.util.concurrent.Delayed (MIT). */
package java.util.concurrent;

public interface Delayed extends Comparable<Delayed> {
    long getDelay(TimeUnit unit);
}
