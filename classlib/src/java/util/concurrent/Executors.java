/* jvmrecomp classlib -- our own java.util.concurrent.Executors (MIT). */
package java.util.concurrent;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class Executors {
    private Executors() {}

    public static ExecutorService newFixedThreadPool(int n) {
        return new ThreadPoolExecutor(n, n, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>());
    }
    public static ExecutorService newFixedThreadPool(int n, ThreadFactory tf) {
        return new ThreadPoolExecutor(n, n, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>(), tf);
    }
    public static ExecutorService newCachedThreadPool() {
        return new ThreadPoolExecutor(0, Integer.MAX_VALUE, 60L, TimeUnit.SECONDS, new SynchronousQueue<Runnable>());
    }
    public static ExecutorService newCachedThreadPool(ThreadFactory tf) {
        return new ThreadPoolExecutor(0, Integer.MAX_VALUE, 60L, TimeUnit.SECONDS, new SynchronousQueue<Runnable>(), tf);
    }
    public static ExecutorService newSingleThreadExecutor() {
        return new Delegated(new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>()));
    }
    public static ExecutorService newSingleThreadExecutor(ThreadFactory tf) {
        return new Delegated(new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<Runnable>(), tf));
    }
    public static ScheduledExecutorService newScheduledThreadPool(int core) { return new ScheduledThreadPoolExecutor(core); }
    public static ScheduledExecutorService newScheduledThreadPool(int core, ThreadFactory tf) { return new ScheduledThreadPoolExecutor(core, tf); }
    public static ScheduledExecutorService newSingleThreadScheduledExecutor() { return new ScheduledThreadPoolExecutor(1); }
    public static ScheduledExecutorService newSingleThreadScheduledExecutor(ThreadFactory tf) { return new ScheduledThreadPoolExecutor(1, tf); }
    public static ExecutorService newWorkStealingPool() { return new ForkJoinPool(); }
    public static ExecutorService newWorkStealingPool(int parallelism) { return new ForkJoinPool(parallelism); }
    public static ExecutorService unconfigurableExecutorService(ExecutorService e) { return new Delegated(e); }

    public static <T> Callable<T> callable(Runnable task, T result) {
        if (task == null) throw new NullPointerException();
        return () -> { task.run(); return result; };
    }
    public static Callable<Object> callable(Runnable task) { return callable(task, null); }

    public static ThreadFactory defaultThreadFactory() { return new DefaultThreadFactory(); }

    /* "pool-N-thread-M", non-daemon, normal priority, as the JDK's */
    static final class DefaultThreadFactory implements ThreadFactory {
        private static final AtomicInteger poolNumber = new AtomicInteger(1);
        private final AtomicInteger threadNumber = new AtomicInteger(1);
        private final String prefix;
        DefaultThreadFactory() { prefix = "pool-" + poolNumber.getAndIncrement() + "-thread-"; }
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, prefix + threadNumber.getAndIncrement());
            if (t.isDaemon()) t.setDaemon(false);
            if (t.getPriority() != Thread.NORM_PRIORITY) t.setPriority(Thread.NORM_PRIORITY);
            return t;
        }
    }

    /* hides the pool's configuration methods (newSingleThreadExecutor) */
    static class Delegated implements ExecutorService {
        private final ExecutorService e;
        Delegated(ExecutorService e) { this.e = e; }
        public void execute(Runnable r) { e.execute(r); }
        public void shutdown() { e.shutdown(); }
        public List<Runnable> shutdownNow() { return e.shutdownNow(); }
        public boolean isShutdown() { return e.isShutdown(); }
        public boolean isTerminated() { return e.isTerminated(); }
        public boolean awaitTermination(long t, TimeUnit u) throws InterruptedException { return e.awaitTermination(t, u); }
        public <T> Future<T> submit(Callable<T> task) { return e.submit(task); }
        public <T> Future<T> submit(Runnable task, T result) { return e.submit(task, result); }
        public Future<?> submit(Runnable task) { return e.submit(task); }
        public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> tasks) throws InterruptedException { return e.invokeAll(tasks); }
        public <T> T invokeAny(Collection<? extends Callable<T>> tasks) throws InterruptedException, ExecutionException { return e.invokeAny(tasks); }
    }
}
