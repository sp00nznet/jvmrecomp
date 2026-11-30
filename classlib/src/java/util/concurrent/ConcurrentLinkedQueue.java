/* jvmrecomp classlib -- our own java.util.concurrent.ConcurrentLinkedQueue (MIT).
 * ponytail: an ArrayDeque whose operations hold its monitor; iteration
 * isn't safe against concurrent writers (the JDK's is weakly consistent). */
package java.util.concurrent;

import java.util.ArrayDeque;

public class ConcurrentLinkedQueue<E> extends ArrayDeque<E> {
    public ConcurrentLinkedQueue() { super(); }
    public synchronized int size() { return super.size(); }
    public synchronized boolean isEmpty() { return super.isEmpty(); }
    public synchronized boolean add(E e) { return super.add(e); }
    public synchronized boolean offer(E e) { return super.offer(e); }
    public synchronized E poll() { return super.poll(); }
    public synchronized E peek() { return super.peek(); }
    public synchronized void clear() { super.clear(); }
    public synchronized void addFirst(E e) { super.addFirst(e); }
    public synchronized void addLast(E e) { super.addLast(e); }
    public synchronized E pollFirst() { return super.pollFirst(); }
    public synchronized E pollLast() { return super.pollLast(); }
}
