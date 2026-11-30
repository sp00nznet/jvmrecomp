/* jvmrecomp classlib -- our own java.util.concurrent.RunnableScheduledFuture (MIT). */
package java.util.concurrent;

public interface RunnableScheduledFuture<V> extends RunnableFuture<V>, ScheduledFuture<V> {
    boolean isPeriodic();
}
