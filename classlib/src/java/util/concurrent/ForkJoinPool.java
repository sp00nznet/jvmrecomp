/* jvmrecomp classlib -- our own java.util.concurrent.ForkJoinPool (MIT).
 * ponytail: an executor of `parallelism` daemon workers over one shared
 * queue, no work stealing and no ForkJoinTask; enough for commonPool() as
 * CompletableFuture's default executor and for plain submit/execute. */
package java.util.concurrent;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class ForkJoinPool extends AbstractExecutorService {
    private static final AtomicInteger poolIds = new AtomicInteger(1);
    private static ForkJoinPool common;
    private final ThreadPoolExecutor exec;
    private final int parallelism;

    public ForkJoinPool() { this(Math.max(1, Runtime.getRuntime().availableProcessors())); }
    public ForkJoinPool(int parallelism) { this(parallelism, "ForkJoinPool-" + poolIds.getAndIncrement() + "-worker-"); }
    private ForkJoinPool(int parallelism, String prefix) {
        if (parallelism <= 0) throw new IllegalArgumentException();
        this.parallelism = parallelism;
        final AtomicInteger n = new AtomicInteger(1);
        exec = new ThreadPoolExecutor(parallelism, parallelism, 60L, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(), r -> {
            Thread t = new Thread(r, prefix + n.getAndIncrement());
            t.setDaemon(true);
            return t;
        });
        exec.allowCoreThreadTimeOut(true);
    }

    public static synchronized ForkJoinPool commonPool() {
        if (common == null) common = new ForkJoinPool(Math.max(1, Runtime.getRuntime().availableProcessors() - 1), "ForkJoinPool.commonPool-worker-");
        return common;
    }
    public static int getCommonPoolParallelism() { return commonPool().parallelism; }
    public int getParallelism() { return parallelism; }

    public void execute(Runnable task) { exec.execute(task); }
    /* the common pool ignores shutdown, as the JDK's */
    public void shutdown() { if (this != common) exec.shutdown(); }
    public List<Runnable> shutdownNow() { return this != common ? exec.shutdownNow() : new java.util.ArrayList<Runnable>(); }
    public boolean isShutdown() { return exec.isShutdown(); }
    public boolean isTerminated() { return exec.isTerminated(); }
    public boolean awaitTermination(long t, TimeUnit u) throws InterruptedException { return exec.awaitTermination(t, u); }
    public boolean awaitQuiescence(long t, TimeUnit u) {
        long end = System.nanoTime() + u.toNanos(t);
        while (exec.getActiveCount() > 0 || !exec.getQueue().isEmpty()) {
            if (System.nanoTime() >= end) return false;
            Thread.yield();
        }
        return true;
    }
}
