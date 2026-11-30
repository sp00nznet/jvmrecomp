/* jvmrecomp classlib -- our own java.util.concurrent.Semaphore (MIT): permits under the object's monitor */
package java.util.concurrent;

public class Semaphore {
    private int permits;
    public Semaphore(int permits) { this.permits = permits; }
    public Semaphore(int permits, boolean fair) { this(permits); }
    public synchronized void acquire() throws InterruptedException { acquire(1); }
    public synchronized void acquire(int n) throws InterruptedException { while (permits < n) wait(); permits -= n; }
    public synchronized void acquireUninterruptibly() {
        boolean intr = false;
        while (permits < 1) { try { wait(); } catch (InterruptedException e) { intr = true; } }
        permits--;
        if (intr) Thread.currentThread().interrupt();
    }
    public synchronized boolean tryAcquire() { if (permits < 1) return false; permits--; return true; }
    public synchronized boolean tryAcquire(long t, TimeUnit u) throws InterruptedException {
        long end = System.nanoTime() + u.toNanos(t);
        while (permits < 1) { long left = end - System.nanoTime(); if (left <= 0) return false; wait(Math.max(1, left / 1000000)); }
        permits--;
        return true;
    }
    public synchronized void release() { permits++; notifyAll(); }
    public synchronized void release(int n) { permits += n; notifyAll(); }
    public synchronized int availablePermits() { return permits; }
}
