/* jvmrecomp classlib -- our own java.util.concurrent.locks.ReentrantLock (MIT),
 * on the object's monitor: an owner and a hold count; waiters wait(). */
package java.util.concurrent.locks;

public class ReentrantLock implements Lock {
    private Thread owner;
    private int holds;
    public ReentrantLock() {}
    public ReentrantLock(boolean fair) {}
    public synchronized void lock() {
        Thread me = Thread.currentThread();
        boolean interrupted = false;
        while (owner != null && owner != me) {
            try { wait(); } catch (InterruptedException e) { interrupted = true; }
        }
        owner = me;
        holds++;
        if (interrupted) me.interrupt();
    }
    public synchronized void lockInterruptibly() throws InterruptedException {
        Thread me = Thread.currentThread();
        while (owner != null && owner != me) wait();
        owner = me;
        holds++;
    }
    public synchronized boolean tryLock() {
        Thread me = Thread.currentThread();
        if (owner != null && owner != me) return false;
        owner = me;
        holds++;
        return true;
    }
    public synchronized void unlock() {
        if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
        if (--holds == 0) { owner = null; notify(); }
    }
    public synchronized boolean isLocked() { return owner != null; }
    public synchronized boolean isHeldByCurrentThread() { return owner == Thread.currentThread(); }
    public synchronized int getHoldCount() { return owner == Thread.currentThread() ? holds : 0; }

    public Condition newCondition() { return new ConditionObject(); }

    /* for Condition.await: let go of every hold, then take them back */
    private synchronized int releaseAll() {
        if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
        int h = holds;
        holds = 0;
        owner = null;
        notify();
        return h;
    }
    private synchronized void reacquire(int h) {
        boolean intr = false;
        while (owner != null) { try { wait(); } catch (InterruptedException e) { intr = true; } }
        owner = Thread.currentThread();
        holds = h;
        if (intr) Thread.currentThread().interrupt();
    }

    /* waiters register on the condition's own monitor before the lock is
     * released, so a signal between the release and the wait isn't lost.
     * ponytail: signals aren't FIFO; a thread that starts waiting after a
     * signal may take it */
    private final class ConditionObject implements Condition {
        private int waiters, signals;
        private long awaitFor(long nanos, boolean timed, boolean interruptible) throws InterruptedException {
            if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
            if (interruptible && Thread.interrupted()) throw new InterruptedException();
            synchronized (this) { waiters++; }
            int h = releaseAll();
            InterruptedException ie = null;
            boolean intr = false;
            long end = System.nanoTime() + nanos;
            synchronized (this) {
                for (;;) {
                    if (signals > 0) { signals--; break; }
                    long left = end - System.nanoTime();
                    if (timed && left <= 0) break;
                    try {
                        if (timed) wait(Math.max(1, left / 1000000)); else wait();
                    } catch (InterruptedException e) {
                        if (interruptible) { ie = e; break; }
                        intr = true;
                    }
                }
                waiters--;
                if (signals > waiters) signals = waiters;
            }
            reacquire(h);
            if (intr) Thread.currentThread().interrupt();
            if (ie != null) throw ie;
            return end - System.nanoTime();
        }
        public void await() throws InterruptedException { awaitFor(0, false, true); }
        public void awaitUninterruptibly() {
            try { awaitFor(0, false, false); } catch (InterruptedException e) { }
        }
        public long awaitNanos(long n) throws InterruptedException { return awaitFor(n, true, true); }
        public boolean await(long t, java.util.concurrent.TimeUnit u) throws InterruptedException { return awaitFor(u.toNanos(t), true, true) > 0; }
        public void signal() {
            if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
            synchronized (this) { if (signals < waiters) { signals++; notifyAll(); } }
        }
        public void signalAll() {
            if (owner != Thread.currentThread()) throw new IllegalMonitorStateException();
            synchronized (this) { signals = waiters; notifyAll(); }
        }
    }
}
