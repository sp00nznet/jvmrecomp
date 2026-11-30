/* jvmrecomp classlib -- our own java.util.concurrent.ThreadPoolExecutor (MIT).
 * Workers are threads from the factory that take tasks from the work queue;
 * the pool's state, its worker set and the counters live under the pool's
 * monitor. execute() follows the JDK's rule: start a core worker, else queue,
 * else start a worker up to the maximum, else reject. Idle workers poll the
 * queue in slices of at most a second and recheck the state, and shutdown
 * interrupts the idle ones, so none is left blocked in take(). */
package java.util.concurrent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class ThreadPoolExecutor extends AbstractExecutorService {
    private static final int RUNNING = 0, SHUTDOWN = 1, STOP = 2, TERMINATED = 3;
    private static final RejectedExecutionHandler defaultHandler = new AbortPolicy();

    private final BlockingQueue<Runnable> workQueue;
    private final HashSet<Worker> workers = new HashSet<>();
    private volatile ThreadFactory threadFactory;
    private volatile RejectedExecutionHandler handler;
    private volatile int corePoolSize, maximumPoolSize;
    private volatile long keepAliveNanos;
    private volatile boolean allowCoreThreadTimeOut;
    private volatile int state;
    private int largestPoolSize;
    private long completedTasks;

    private final class Worker implements Runnable {
        Runnable first;
        Thread thread;
        boolean idle;
        long completed;
        Worker(Runnable first) { this.first = first; }
        public void run() { runWorker(this); }
    }

    public ThreadPoolExecutor(int core, int max, long keepAlive, TimeUnit unit, BlockingQueue<Runnable> queue) {
        this(core, max, keepAlive, unit, queue, Executors.defaultThreadFactory(), defaultHandler);
    }
    public ThreadPoolExecutor(int core, int max, long keepAlive, TimeUnit unit, BlockingQueue<Runnable> queue, ThreadFactory tf) {
        this(core, max, keepAlive, unit, queue, tf, defaultHandler);
    }
    public ThreadPoolExecutor(int core, int max, long keepAlive, TimeUnit unit, BlockingQueue<Runnable> queue, RejectedExecutionHandler h) {
        this(core, max, keepAlive, unit, queue, Executors.defaultThreadFactory(), h);
    }
    public ThreadPoolExecutor(int core, int max, long keepAlive, TimeUnit unit, BlockingQueue<Runnable> queue,
                              ThreadFactory tf, RejectedExecutionHandler h) {
        if (core < 0 || max <= 0 || max < core || keepAlive < 0) throw new IllegalArgumentException();
        if (queue == null || tf == null || h == null) throw new NullPointerException();
        corePoolSize = core;
        maximumPoolSize = max;
        keepAliveNanos = unit.toNanos(keepAlive);
        workQueue = queue;
        threadFactory = tf;
        handler = h;
    }

    public void execute(Runnable command) {
        if (command == null) throw new NullPointerException();
        synchronized (this) {
            if (state != RUNNING) { reject(command); return; }
            if (workers.size() < corePoolSize && addWorker(command)) return;
        }
        if (workQueue.offer(command)) {
            boolean rej = false;
            synchronized (this) {
                if (state != RUNNING && workQueue.remove(command)) rej = true;
                else if (workers.isEmpty()) addWorker(null);
            }
            if (rej) reject(command);
            return;
        }
        synchronized (this) {
            if (state == RUNNING && workers.size() < maximumPoolSize && addWorker(command)) return;
        }
        reject(command);
    }
    final void reject(Runnable command) { handler.rejectedExecution(command, this); }

    /* under the monitor */
    private boolean addWorker(Runnable first) {
        Worker w = new Worker(first);
        Thread t = threadFactory.newThread(w);
        if (t == null) return false;
        w.thread = t;
        workers.add(w);
        if (workers.size() > largestPoolSize) largestPoolSize = workers.size();
        t.start();
        return true;
    }

    private void runWorker(Worker w) {
        Runnable task = w.first;
        w.first = null;
        Throwable failed = null;
        try {
            while (task != null || (task = getTask(w)) != null) {
                /* an idle worker's wake-up interrupt must not reach the task */
                if (state >= STOP) { if (!w.thread.isInterrupted()) w.thread.interrupt(); }
                else Thread.interrupted();
                Throwable thrown = null;
                beforeExecute(w.thread, task);
                try { task.run(); } catch (Throwable t) { thrown = t; }
                afterExecute(task, thrown);
                synchronized (this) { w.completed++; }
                task = null;
                if (thrown != null) { failed = thrown; break; }
            }
        } finally {
            workerExit(w, failed != null);
        }
        if (failed != null) ThreadPoolExecutor.<RuntimeException>sneakyThrow(failed);
    }
    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneakyThrow(Throwable t) throws T { throw (T) t; }

    private Runnable getTask(Worker w) {
        long idleSince = System.nanoTime();
        for (;;) {
            long slice = 1000000000L;
            synchronized (this) {
                if (state >= STOP || (state == SHUTDOWN && workQueue.isEmpty())) return null;
                int n = workers.size();
                boolean timed = allowCoreThreadTimeOut || n > corePoolSize;
                long left = keepAliveNanos - (System.nanoTime() - idleSince);
                if ((n > maximumPoolSize || (timed && left <= 0)) && (n > 1 || workQueue.isEmpty())) return null;
                if (timed) slice = Math.max(1L, Math.min(left, slice));
                w.idle = true;
            }
            Runnable r = null;
            try {
                r = workQueue.poll(slice, TimeUnit.NANOSECONDS);
            } catch (InterruptedException e) {
            }
            synchronized (this) { w.idle = false; }
            if (r != null) return r;
        }
    }

    private void workerExit(Worker w, boolean abrupt) {
        boolean replace = false;
        synchronized (this) {
            completedTasks += w.completed;
            workers.remove(w);
            if (state < STOP) {
                int min = allowCoreThreadTimeOut ? 0 : corePoolSize;
                if (min == 0 && !workQueue.isEmpty()) min = 1;
                replace = abrupt || workers.size() < min;
                if (replace && state != RUNNING && workQueue.isEmpty()) replace = false;
            }
            if (replace) addWorker(null);
            if (state >= SHUTDOWN) interruptIdle();
            tryTerminate();
        }
    }

    /* under the monitor */
    private void interruptIdle() {
        for (Worker w : workers) if (w.idle && w.thread != null) w.thread.interrupt();
    }
    /* under the monitor */
    private void tryTerminate() {
        if (state == TERMINATED || state == RUNNING || !workers.isEmpty()) return;
        if (state == SHUTDOWN && !workQueue.isEmpty()) return;
        state = TERMINATED;
        try { terminated(); } finally { notifyAll(); }
    }

    public void shutdown() {
        synchronized (this) {
            if (state < SHUTDOWN) state = SHUTDOWN;
            interruptIdle();
            onShutdown();
            tryTerminate();
        }
    }
    void onShutdown() {}
    public List<Runnable> shutdownNow() {
        List<Runnable> left = new ArrayList<>();
        synchronized (this) {
            if (state < STOP) state = STOP;
            for (Worker w : workers) if (w.thread != null) w.thread.interrupt();
            workQueue.drainTo(left);
            tryTerminate();
        }
        return left;
    }
    public boolean isShutdown() { return state != RUNNING; }
    public boolean isTerminating() { int s = state; return s != RUNNING && s != TERMINATED; }
    public boolean isTerminated() { return state == TERMINATED; }
    boolean isStopped() { return state >= STOP; }
    public synchronized boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
        long end = System.nanoTime() + unit.toNanos(timeout);
        while (state != TERMINATED) {
            long left = end - System.nanoTime();
            if (left <= 0) return false;
            wait(Math.max(1, Math.min(left / 1000000, 1000L)));
        }
        return true;
    }

    protected void beforeExecute(Thread t, Runnable r) {}
    protected void afterExecute(Runnable r, Throwable t) {}
    protected void terminated() {}

    public boolean prestartCoreThread() {
        synchronized (this) { return state == RUNNING && workers.size() < corePoolSize && addWorker(null); }
    }
    public int prestartAllCoreThreads() {
        int n = 0;
        while (prestartCoreThread()) n++;
        return n;
    }
    void ensurePrestart() {
        synchronized (this) {
            if (workers.size() < corePoolSize || workers.isEmpty()) addWorker(null);
        }
    }
    public boolean remove(Runnable task) {
        boolean r = workQueue.remove(task);
        synchronized (this) { tryTerminate(); }
        return r;
    }
    public void purge() {
        List<Runnable> all = new ArrayList<>(workQueue);
        for (Runnable r : all) if (r instanceof Future && ((Future<?>) r).isCancelled()) workQueue.remove(r);
    }

    public void setThreadFactory(ThreadFactory tf) { if (tf == null) throw new NullPointerException(); threadFactory = tf; }
    public ThreadFactory getThreadFactory() { return threadFactory; }
    public void setRejectedExecutionHandler(RejectedExecutionHandler h) { if (h == null) throw new NullPointerException(); handler = h; }
    public RejectedExecutionHandler getRejectedExecutionHandler() { return handler; }
    public void setCorePoolSize(int n) {
        if (n < 0 || n > maximumPoolSize) throw new IllegalArgumentException();
        synchronized (this) {
            corePoolSize = n;
            if (workers.size() > n) interruptIdle();
            else while (state == RUNNING && workers.size() < n && !workQueue.isEmpty() && addWorker(null)) { }
        }
    }
    public int getCorePoolSize() { return corePoolSize; }
    public void setMaximumPoolSize(int n) {
        if (n <= 0 || n < corePoolSize) throw new IllegalArgumentException();
        synchronized (this) { maximumPoolSize = n; if (workers.size() > n) interruptIdle(); }
    }
    public int getMaximumPoolSize() { return maximumPoolSize; }
    public void setKeepAliveTime(long t, TimeUnit unit) {
        if (t < 0 || (t == 0 && allowCoreThreadTimeOut)) throw new IllegalArgumentException();
        keepAliveNanos = unit.toNanos(t);
    }
    public long getKeepAliveTime(TimeUnit unit) { return unit.convert(keepAliveNanos, TimeUnit.NANOSECONDS); }
    public void allowCoreThreadTimeOut(boolean v) {
        if (v && keepAliveNanos <= 0) throw new IllegalArgumentException("Core threads must have nonzero keep alive times");
        allowCoreThreadTimeOut = v;
    }
    public boolean allowsCoreThreadTimeOut() { return allowCoreThreadTimeOut; }
    public BlockingQueue<Runnable> getQueue() { return workQueue; }
    public synchronized int getPoolSize() { return state == TERMINATED ? 0 : workers.size(); }
    public synchronized int getActiveCount() {
        int n = 0;
        for (Worker w : workers) if (!w.idle) n++;
        return n;
    }
    public synchronized int getLargestPoolSize() { return largestPoolSize; }
    public synchronized long getCompletedTaskCount() {
        long n = completedTasks;
        for (Worker w : workers) n += w.completed;
        return n;
    }
    public long getTaskCount() { return getCompletedTaskCount() + getActiveCount() + workQueue.size(); }

    public static class AbortPolicy implements RejectedExecutionHandler {
        public AbortPolicy() {}
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            throw new RejectedExecutionException("Task " + r + " rejected from " + e);
        }
    }
    public static class CallerRunsPolicy implements RejectedExecutionHandler {
        public CallerRunsPolicy() {}
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) { if (!e.isShutdown()) r.run(); }
    }
    public static class DiscardPolicy implements RejectedExecutionHandler {
        public DiscardPolicy() {}
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {}
    }
    public static class DiscardOldestPolicy implements RejectedExecutionHandler {
        public DiscardOldestPolicy() {}
        public void rejectedExecution(Runnable r, ThreadPoolExecutor e) {
            if (!e.isShutdown()) { e.getQueue().poll(); e.execute(r); }
        }
    }
}
