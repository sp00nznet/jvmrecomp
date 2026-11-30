/* jvmrecomp classlib -- our own java.util.concurrent.ExecutorService (MIT). */
package java.util.concurrent;

import java.util.Collection;
import java.util.List;

public interface ExecutorService extends Executor, AutoCloseable {
    void shutdown();
    List<Runnable> shutdownNow();
    boolean isShutdown();
    boolean isTerminated();
    boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException;
    <T> Future<T> submit(Callable<T> task);
    <T> Future<T> submit(Runnable task, T result);
    Future<?> submit(Runnable task);
    <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) throws InterruptedException;
    <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws InterruptedException, ExecutionException;
    default void close() {
        shutdown();
        boolean interrupted = false;
        while (!isTerminated()) {
            try { awaitTermination(1L, TimeUnit.DAYS); } catch (InterruptedException e) { interrupted = true; shutdownNow(); }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }
}
