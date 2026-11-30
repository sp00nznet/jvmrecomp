/* jvmrecomp classlib -- our own java.util.concurrent.RunnableFuture (MIT). */
package java.util.concurrent;

public interface RunnableFuture<V> extends Runnable, Future<V> {
    void run();
}
