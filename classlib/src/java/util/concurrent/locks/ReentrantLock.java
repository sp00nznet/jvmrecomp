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
}
