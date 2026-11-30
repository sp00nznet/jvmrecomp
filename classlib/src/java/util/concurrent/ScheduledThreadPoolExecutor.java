/* jvmrecomp classlib -- our own java.util.concurrent.ScheduledThreadPoolExecutor (MIT).
 * A ThreadPoolExecutor over a delay queue: a PriorityQueue of scheduled
 * tasks by trigger time, under the queue's monitor; a taker waits until the
 * head's time. Periodic tasks put themselves back after each run. */
package java.util.concurrent;

import java.util.AbstractQueue;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.PriorityQueue;
import java.util.concurrent.atomic.AtomicLong;

public class ScheduledThreadPoolExecutor extends ThreadPoolExecutor implements ScheduledExecutorService {
    private static final AtomicLong sequencer = new AtomicLong();
    private volatile boolean continueExistingPeriodicTasksAfterShutdown;
    private volatile boolean executeExistingDelayedTasksAfterShutdown = true;
    private volatile boolean removeOnCancel;

    public ScheduledThreadPoolExecutor(int core) {
        super(core, Integer.MAX_VALUE, 10L, TimeUnit.MILLISECONDS, new DelayedWorkQueue());
    }
    public ScheduledThreadPoolExecutor(int core, ThreadFactory tf) {
        super(core, Integer.MAX_VALUE, 10L, TimeUnit.MILLISECONDS, new DelayedWorkQueue(), tf);
    }
    public ScheduledThreadPoolExecutor(int core, RejectedExecutionHandler h) {
        super(core, Integer.MAX_VALUE, 10L, TimeUnit.MILLISECONDS, new DelayedWorkQueue(), h);
    }
    public ScheduledThreadPoolExecutor(int core, ThreadFactory tf, RejectedExecutionHandler h) {
        super(core, Integer.MAX_VALUE, 10L, TimeUnit.MILLISECONDS, new DelayedWorkQueue(), tf, h);
    }

    private class Task<V> extends FutureTask<V> implements RunnableScheduledFuture<V> {
        private final long seq = sequencer.getAndIncrement();
        private volatile long time;
        /* > 0 fixed rate, < 0 fixed delay, 0 one-shot */
        private final long period;
        Task(Runnable r, V result, long time, long period) { super(r, result); this.time = time; this.period = period; }
        Task(Callable<V> c, long time) { super(c); this.time = time; this.period = 0; }
        public long getDelay(TimeUnit unit) { return unit.convert(time - System.nanoTime(), TimeUnit.NANOSECONDS); }
        public int compareTo(Delayed o) {
            if (o == this) return 0;
            if (o instanceof Task) {
                Task<?> t = (Task<?>) o;
                long d = time - t.time;
                return d < 0 ? -1 : d > 0 ? 1 : seq < t.seq ? -1 : 1;
            }
            long d = getDelay(TimeUnit.NANOSECONDS) - o.getDelay(TimeUnit.NANOSECONDS);
            return d < 0 ? -1 : d > 0 ? 1 : 0;
        }
        public boolean isPeriodic() { return period != 0; }
        public boolean cancel(boolean mayInterrupt) {
            boolean c = super.cancel(mayInterrupt);
            if (c && removeOnCancel) getQueue().remove(this);
            return c;
        }
        public void run() {
            if (!canRunNow(isPeriodic())) { cancel(false); return; }
            if (!isPeriodic()) { super.run(); return; }
            if (runAndReset()) {
                time = period > 0 ? time + period : System.nanoTime() - period;
                requeue(this);
            }
        }
    }

    boolean canRunNow(boolean periodic) {
        if (!isShutdown()) return true;
        if (isStopped()) return false;
        return periodic ? continueExistingPeriodicTasksAfterShutdown : executeExistingDelayedTasksAfterShutdown;
    }
    private void requeue(Task<?> t) {
        if (canRunNow(true)) {
            getQueue().add(t);
            if (!canRunNow(true) && getQueue().remove(t)) t.cancel(false);
            else ensurePrestart();
        }
    }
    private void delayedExecute(Task<?> t) {
        if (isShutdown()) { reject(t); return; }
        getQueue().add(t);
        if (isShutdown() && !canRunNow(t.isPeriodic()) && getQueue().remove(t)) t.cancel(false);
        else ensurePrestart();
    }
    void onShutdown() {
        boolean keepDelayed = executeExistingDelayedTasksAfterShutdown;
        boolean keepPeriodic = continueExistingPeriodicTasksAfterShutdown;
        for (Object o : getQueue().toArray()) {
            if (o instanceof Task) {
                Task<?> t = (Task<?>) o;
                if ((t.isPeriodic() ? !keepPeriodic : !keepDelayed) || t.isCancelled()) {
                    if (getQueue().remove(t)) t.cancel(false);
                }
            }
        }
    }

    private static long trigger(long delay, TimeUnit unit) {
        long d = unit.toNanos(delay < 0 ? 0 : delay);
        return System.nanoTime() + d;
    }
    public ScheduledFuture<?> schedule(Runnable command, long delay, TimeUnit unit) {
        if (command == null || unit == null) throw new NullPointerException();
        Task<Void> t = new Task<Void>(command, null, trigger(delay, unit), 0);
        delayedExecute(t);
        return t;
    }
    public <V> ScheduledFuture<V> schedule(Callable<V> callable, long delay, TimeUnit unit) {
        if (callable == null || unit == null) throw new NullPointerException();
        Task<V> t = new Task<V>(callable, trigger(delay, unit));
        delayedExecute(t);
        return t;
    }
    public ScheduledFuture<?> scheduleAtFixedRate(Runnable command, long initialDelay, long period, TimeUnit unit) {
        if (command == null || unit == null) throw new NullPointerException();
        if (period <= 0) throw new IllegalArgumentException();
        Task<Void> t = new Task<Void>(command, null, trigger(initialDelay, unit), unit.toNanos(period));
        delayedExecute(t);
        return t;
    }
    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable command, long initialDelay, long delay, TimeUnit unit) {
        if (command == null || unit == null) throw new NullPointerException();
        if (delay <= 0) throw new IllegalArgumentException();
        Task<Void> t = new Task<Void>(command, null, trigger(initialDelay, unit), -unit.toNanos(delay));
        delayedExecute(t);
        return t;
    }
    public void execute(Runnable command) { schedule(command, 0, TimeUnit.NANOSECONDS); }
    public Future<?> submit(Runnable task) { return schedule(task, 0, TimeUnit.NANOSECONDS); }
    public <T> Future<T> submit(Runnable task, T result) { return schedule(Executors.callable(task, result), 0, TimeUnit.NANOSECONDS); }
    public <T> Future<T> submit(Callable<T> task) { return schedule(task, 0, TimeUnit.NANOSECONDS); }

    public void setContinueExistingPeriodicTasksAfterShutdownPolicy(boolean v) { continueExistingPeriodicTasksAfterShutdown = v; }
    public boolean getContinueExistingPeriodicTasksAfterShutdownPolicy() { return continueExistingPeriodicTasksAfterShutdown; }
    public void setExecuteExistingDelayedTasksAfterShutdownPolicy(boolean v) { executeExistingDelayedTasksAfterShutdown = v; }
    public boolean getExecuteExistingDelayedTasksAfterShutdownPolicy() { return executeExistingDelayedTasksAfterShutdown; }
    public void setRemoveOnCancelPolicy(boolean v) { removeOnCancel = v; }
    public boolean getRemoveOnCancelPolicy() { return removeOnCancel; }

    static class DelayedWorkQueue extends AbstractQueue<Runnable> implements BlockingQueue<Runnable> {
        private final PriorityQueue<Runnable> q = new PriorityQueue<>(16, (a, b) -> ((Delayed) a).compareTo((Delayed) b));

        private Runnable ready() {
            Runnable h = q.peek();
            if (h == null || ((Delayed) h).getDelay(TimeUnit.NANOSECONDS) > 0) return null;
            return q.poll();
        }
        public synchronized boolean offer(Runnable r) {
            if (r == null) throw new NullPointerException();
            q.offer(r);
            notifyAll();
            return true;
        }
        public void put(Runnable r) { offer(r); }
        public boolean offer(Runnable r, long t, TimeUnit u) { return offer(r); }
        public synchronized Runnable poll() { return ready(); }
        public synchronized Runnable peek() { return q.peek(); }
        public synchronized Runnable take() throws InterruptedException {
            for (;;) {
                Runnable r = ready();
                if (r != null) return r;
                Runnable h = q.peek();
                if (h == null) wait();
                else wait(Math.max(1, ((Delayed) h).getDelay(TimeUnit.MILLISECONDS)));
            }
        }
        public synchronized Runnable poll(long timeout, TimeUnit unit) throws InterruptedException {
            long end = System.nanoTime() + unit.toNanos(timeout);
            for (;;) {
                Runnable r = ready();
                if (r != null) return r;
                long left = end - System.nanoTime();
                if (left <= 0) return null;
                Runnable h = q.peek();
                if (h != null) left = Math.min(left, ((Delayed) h).getDelay(TimeUnit.NANOSECONDS));
                wait(Math.max(1, left / 1000000));
            }
        }
        public synchronized boolean remove(Object o) { return q.remove(o); }
        public synchronized boolean contains(Object o) { return q.contains(o); }
        public synchronized int size() { return q.size(); }
        public synchronized boolean isEmpty() { return q.isEmpty(); }
        public synchronized void clear() { q.clear(); }
        public int remainingCapacity() { return Integer.MAX_VALUE; }
        public synchronized int drainTo(Collection<? super Runnable> c) {
            int n = 0;
            Runnable r;
            while ((r = ready()) != null) { c.add(r); n++; }
            return n;
        }
        public synchronized Object[] toArray() { return q.toArray(); }
        public synchronized Iterator<Runnable> iterator() { return new ArrayList<Runnable>(q).iterator(); }
    }
}
