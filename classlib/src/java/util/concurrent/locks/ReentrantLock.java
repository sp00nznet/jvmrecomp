/* jvmrecomp classlib -- our own java.util.concurrent.locks.ReentrantLock (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent.locks;

public class ReentrantLock implements Lock {
    private int holds;
    public ReentrantLock() {}
    public ReentrantLock(boolean fair) {}
    public void lock() { holds++; }
    public void unlock() {
        if (holds == 0) throw new IllegalMonitorStateException();
        holds--;
    }
    public boolean tryLock() { holds++; return true; }
    public boolean isLocked() { return holds > 0; }
    public boolean isHeldByCurrentThread() { return holds > 0; }
}
