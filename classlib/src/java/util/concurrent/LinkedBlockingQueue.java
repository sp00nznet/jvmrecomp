/* jvmrecomp classlib -- our own java.util.concurrent.LinkedBlockingQueue (MIT):
 * an ArrayDeque under the queue's monitor; waiters wait()/notifyAll().
 * ponytail: one lock for both ends (the JDK's has two) */
package java.util.concurrent;

import java.util.AbstractQueue;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;

public class LinkedBlockingQueue<E> extends AbstractQueue<E> implements BlockingQueue<E> {
    private final ArrayDeque<E> q = new ArrayDeque<>();
    private final int capacity;
    public LinkedBlockingQueue() { this(Integer.MAX_VALUE); }
    public LinkedBlockingQueue(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException();
        this.capacity = capacity;
    }
    public LinkedBlockingQueue(Collection<? extends E> c) { this(); for (E e : c) add(e); }

    public synchronized int size() { return q.size(); }
    public synchronized boolean isEmpty() { return q.isEmpty(); }
    public synchronized int remainingCapacity() { return capacity - q.size(); }
    public synchronized boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        if (q.size() >= capacity) return false;
        q.addLast(e);
        notifyAll();
        return true;
    }
    public synchronized void put(E e) throws InterruptedException {
        if (e == null) throw new NullPointerException();
        while (q.size() >= capacity) wait();
        q.addLast(e);
        notifyAll();
    }
    public synchronized boolean offer(E e, long timeout, TimeUnit unit) throws InterruptedException {
        if (e == null) throw new NullPointerException();
        long end = System.nanoTime() + unit.toNanos(timeout);
        while (q.size() >= capacity) {
            long left = end - System.nanoTime();
            if (left <= 0) return false;
            wait(Math.max(1, left / 1000000));
        }
        q.addLast(e);
        notifyAll();
        return true;
    }
    public synchronized E poll() {
        E e = q.pollFirst();
        if (e != null) notifyAll();
        return e;
    }
    public synchronized E take() throws InterruptedException {
        while (q.isEmpty()) wait();
        E e = q.pollFirst();
        notifyAll();
        return e;
    }
    public synchronized E poll(long timeout, TimeUnit unit) throws InterruptedException {
        long end = System.nanoTime() + unit.toNanos(timeout);
        while (q.isEmpty()) {
            long left = end - System.nanoTime();
            if (left <= 0) return null;
            wait(Math.max(1, left / 1000000));
        }
        E e = q.pollFirst();
        notifyAll();
        return e;
    }
    public synchronized E peek() { return q.peekFirst(); }
    public synchronized void clear() { q.clear(); notifyAll(); }
    public synchronized boolean remove(Object o) {
        for (Iterator<E> it = q.iterator(); it.hasNext(); ) if (it.next().equals(o)) { it.remove(); notifyAll(); return true; }
        return false;
    }
    public synchronized boolean contains(Object o) {
        for (E e : q) if (e.equals(o)) return true;
        return false;
    }
    public synchronized int drainTo(Collection<? super E> c) {
        int n = 0;
        E e;
        while ((e = q.pollFirst()) != null) { c.add(e); n++; }
        notifyAll();
        return n;
    }
    public synchronized int drainTo(Collection<? super E> c, int max) {
        int n = 0;
        E e;
        while (n < max && (e = q.pollFirst()) != null) { c.add(e); n++; }
        notifyAll();
        return n;
    }
    /* a snapshot (weakly consistent, like the JDK's) */
    public synchronized Iterator<E> iterator() { return new ArrayList<E>(q).iterator(); }
    public synchronized Object[] toArray() { return q.toArray(); }
}
