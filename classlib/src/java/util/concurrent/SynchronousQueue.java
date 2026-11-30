/* jvmrecomp classlib -- our own java.util.concurrent.SynchronousQueue (MIT):
 * a hand-off slot under the queue's monitor. offer succeeds only while a
 * taker waits; put waits for one. ponytail: fairness is ignored. */
package java.util.concurrent;

import java.util.AbstractQueue;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

public class SynchronousQueue<E> extends AbstractQueue<E> implements BlockingQueue<E> {
    private int takers;
    private E slot;
    public SynchronousQueue() {}
    public SynchronousQueue(boolean fair) {}

    public synchronized boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        if (slot != null || takers == 0) return false;
        slot = e;
        notifyAll();
        return true;
    }
    public synchronized boolean offer(E e, long timeout, TimeUnit unit) throws InterruptedException {
        if (e == null) throw new NullPointerException();
        long end = System.nanoTime() + unit.toNanos(timeout);
        while (slot != null || takers == 0) {
            long left = end - System.nanoTime();
            if (left <= 0) return false;
            wait(Math.max(1, left / 1000000));
        }
        slot = e;
        notifyAll();
        return true;
    }
    public synchronized void put(E e) throws InterruptedException {
        if (e == null) throw new NullPointerException();
        while (slot != null || takers == 0) wait();
        slot = e;
        notifyAll();
    }
    public synchronized E take() throws InterruptedException {
        takers++;
        try {
            notifyAll();
            while (slot == null) wait();
            return grab();
        } finally { takers--; }
    }
    public synchronized E poll(long timeout, TimeUnit unit) throws InterruptedException {
        takers++;
        try {
            notifyAll();
            long end = System.nanoTime() + unit.toNanos(timeout);
            while (slot == null) {
                long left = end - System.nanoTime();
                if (left <= 0) return null;
                wait(Math.max(1, left / 1000000));
            }
            return grab();
        } finally { takers--; }
    }
    private E grab() { E e = slot; slot = null; notifyAll(); return e; }
    public synchronized E poll() { return null; }
    public E peek() { return null; }
    public int size() { return 0; }
    public boolean isEmpty() { return true; }
    public int remainingCapacity() { return 0; }
    public int drainTo(Collection<? super E> c) { return 0; }
    public Iterator<E> iterator() { return new ArrayList<E>().iterator(); }
}
