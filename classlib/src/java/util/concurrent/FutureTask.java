/* jvmrecomp classlib -- our own java.util.concurrent.FutureTask (MIT): a
 * state, an outcome and the runner, under the task's monitor; get() waits. */
package java.util.concurrent;

public class FutureTask<V> implements RunnableFuture<V> {
    private static final int NEW = 0, DONE = 1, FAILED = 2, CANCELLED = 3;
    private Callable<V> callable;
    private int state;
    private Object outcome;
    private Thread runner;

    public FutureTask(Callable<V> callable) {
        if (callable == null) throw new NullPointerException();
        this.callable = callable;
    }
    public FutureTask(Runnable runnable, V result) { this(Executors.callable(runnable, result)); }

    public void run() {
        Callable<V> c;
        synchronized (this) {
            if (state != NEW || runner != null) return;
            runner = Thread.currentThread();
            c = callable;
        }
        try {
            V v;
            try { v = c.call(); } catch (Throwable t) { setException(t); return; }
            set(v);
        } finally {
            synchronized (this) { runner = null; }
        }
    }

    /* runs the task without setting a result (periodic tasks); false once it
     * failed or was cancelled */
    protected boolean runAndReset() {
        Callable<V> c;
        synchronized (this) {
            if (state != NEW || runner != null) return false;
            runner = Thread.currentThread();
            c = callable;
        }
        try {
            try { c.call(); } catch (Throwable t) { setException(t); return false; }
        } finally {
            synchronized (this) { runner = null; }
        }
        synchronized (this) { return state == NEW; }
    }

    private boolean finish(int s, Object o) {
        synchronized (this) {
            if (state != NEW) return false;
            state = s;
            outcome = o;
            callable = null;
            notifyAll();
        }
        done();
        return true;
    }
    protected void done() {}
    protected void set(V v) { finish(DONE, v); }
    protected void setException(Throwable t) { finish(FAILED, t); }

    public boolean cancel(boolean mayInterruptIfRunning) {
        Thread r;
        synchronized (this) {
            if (state != NEW) return false;
            state = CANCELLED;
            r = runner;
            callable = null;
            notifyAll();
        }
        if (mayInterruptIfRunning && r != null) r.interrupt();
        done();
        return true;
    }
    public synchronized boolean isCancelled() { return state == CANCELLED; }
    public synchronized boolean isDone() { return state != NEW; }

    public synchronized V get() throws InterruptedException, ExecutionException {
        while (state == NEW) wait();
        return report();
    }
    public synchronized V get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        long end = System.nanoTime() + unit.toNanos(timeout);
        while (state == NEW) {
            long left = end - System.nanoTime();
            if (left <= 0) throw new TimeoutException();
            wait(Math.max(1, left / 1000000));
        }
        return report();
    }
    @SuppressWarnings("unchecked")
    private V report() throws ExecutionException {
        if (state == CANCELLED) throw new CancellationException();
        if (state == FAILED) throw new ExecutionException((Throwable) outcome);
        return (V) outcome;
    }
}
