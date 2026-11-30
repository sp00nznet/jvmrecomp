/* jvmrecomp classlib -- our own java.util.concurrent.AbstractExecutorService (MIT). */
package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public abstract class AbstractExecutorService implements ExecutorService {
    public AbstractExecutorService() {}
    protected <T> RunnableFuture<T> newTaskFor(Runnable runnable, T value) { return new FutureTask<T>(runnable, value); }
    protected <T> RunnableFuture<T> newTaskFor(Callable<T> callable) { return new FutureTask<T>(callable); }
    public Future<?> submit(Runnable task) {
        if (task == null) throw new NullPointerException();
        RunnableFuture<Void> f = newTaskFor(task, null);
        execute(f);
        return f;
    }
    public <T> Future<T> submit(Runnable task, T result) {
        if (task == null) throw new NullPointerException();
        RunnableFuture<T> f = newTaskFor(task, result);
        execute(f);
        return f;
    }
    public <T> Future<T> submit(Callable<T> task) {
        if (task == null) throw new NullPointerException();
        RunnableFuture<T> f = newTaskFor(task);
        execute(f);
        return f;
    }
    public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) throws InterruptedException {
        List<Future<T>> fs = new ArrayList<>();
        for (Callable<T> c : tasks) fs.add(submit(c));
        for (Future<T> f : fs) {
            try { f.get(); } catch (ExecutionException e) { } catch (CancellationException e) { }
        }
        return fs;
    }
    /* ponytail: runs them all and returns the first that completed normally
     * (the JDK returns the first to finish and cancels the rest) */
    public <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws InterruptedException, ExecutionException {
        ExecutionException last = null;
        for (Future<T> f : invokeAll(tasks)) {
            try { return f.get(); } catch (ExecutionException e) { last = e; } catch (CancellationException e) { }
        }
        throw last != null ? last : new ExecutionException(new IllegalArgumentException());
    }
}
