/* jvmrecomp classlib -- our own java.util.concurrent.locks.ReentrantReadWriteLock (MIT):
 * readers share, a writer excludes them; both reentrant, under one monitor.
 * ponytail: no fairness, no read-to-write upgrade (as the JDK's) */
package java.util.concurrent.locks;

import java.util.HashMap;

public class ReentrantReadWriteLock implements ReadWriteLock {
    private final HashMap<Thread, Integer> readers = new HashMap<>();
    private Thread writer;
    private int writeHolds;
    private final ReadLock readLock = new ReadLock(this);
    private final WriteLock writeLock = new WriteLock(this);

    public ReentrantReadWriteLock() {}
    public ReentrantReadWriteLock(boolean fair) {}
    public ReadLock readLock() { return readLock; }
    public WriteLock writeLock() { return writeLock; }

    synchronized void lockRead() {
        Thread me = Thread.currentThread();
        boolean intr = false;
        while (writer != null && writer != me) { try { wait(); } catch (InterruptedException e) { intr = true; } }
        Integer n = readers.get(me);
        readers.put(me, n == null ? 1 : n + 1);
        if (intr) me.interrupt();
    }
    synchronized boolean tryLockRead() {
        Thread me = Thread.currentThread();
        if (writer != null && writer != me) return false;
        Integer n = readers.get(me);
        readers.put(me, n == null ? 1 : n + 1);
        return true;
    }
    synchronized void unlockRead() {
        Thread me = Thread.currentThread();
        Integer n = readers.get(me);
        if (n == null) throw new IllegalMonitorStateException();
        if (n == 1) readers.remove(me); else readers.put(me, n - 1);
        notifyAll();
    }
    private boolean othersReading(Thread me) {
        for (Thread t : readers.keySet()) if (t != me) return true;
        return false;
    }
    synchronized void lockWrite() {
        Thread me = Thread.currentThread();
        boolean intr = false;
        while ((writer != null && writer != me) || othersReading(me)) { try { wait(); } catch (InterruptedException e) { intr = true; } }
        writer = me;
        writeHolds++;
        if (intr) me.interrupt();
    }
    synchronized boolean tryLockWrite() {
        Thread me = Thread.currentThread();
        if ((writer != null && writer != me) || othersReading(me)) return false;
        writer = me;
        writeHolds++;
        return true;
    }
    synchronized void unlockWrite() {
        if (writer != Thread.currentThread()) throw new IllegalMonitorStateException();
        if (--writeHolds == 0) { writer = null; notifyAll(); }
    }
    public synchronized boolean isWriteLocked() { return writer != null; }
    public synchronized boolean isWriteLockedByCurrentThread() { return writer == Thread.currentThread(); }
    public synchronized int getReadLockCount() { int n = 0; for (int c : readers.values()) n += c; return n; }

    public static class ReadLock implements Lock {
        private final ReentrantReadWriteLock l;
        protected ReadLock(ReentrantReadWriteLock l) { this.l = l; }
        public void lock() { l.lockRead(); }
        public void unlock() { l.unlockRead(); }
        public boolean tryLock() { return l.tryLockRead(); }
    }
    public static class WriteLock implements Lock {
        private final ReentrantReadWriteLock l;
        protected WriteLock(ReentrantReadWriteLock l) { this.l = l; }
        public void lock() { l.lockWrite(); }
        public void unlock() { l.unlockWrite(); }
        public boolean tryLock() { return l.tryLockWrite(); }
        public boolean isHeldByCurrentThread() { return l.isWriteLockedByCurrentThread(); }
    }
}
