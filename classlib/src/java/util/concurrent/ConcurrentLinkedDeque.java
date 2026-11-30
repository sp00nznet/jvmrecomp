/* jvmrecomp classlib -- our own java.util.concurrent.ConcurrentLinkedDeque (MIT): an ArrayDeque under its monitor; iteration is a snapshot */
package java.util.concurrent;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;

public class ConcurrentLinkedDeque<E> extends ArrayDeque<E> {
    public ConcurrentLinkedDeque() { super(); }
    public synchronized int size() { return super.size(); }
    public synchronized boolean isEmpty() { return super.isEmpty(); }
    public synchronized boolean add(E e) { return super.add(e); }
    public synchronized boolean offer(E e) { return super.offer(e); }
    public synchronized void addFirst(E e) { super.addFirst(e); }
    public synchronized void addLast(E e) { super.addLast(e); }
    public synchronized E poll() { return super.poll(); }
    public synchronized E pollFirst() { return super.pollFirst(); }
    public synchronized E pollLast() { return super.pollLast(); }
    public synchronized E peek() { return super.peek(); }
    public synchronized E peekFirst() { return super.peekFirst(); }
    public synchronized E peekLast() { return super.peekLast(); }
    public synchronized void push(E e) { super.push(e); }
    public synchronized E pop() { return super.pop(); }
    public synchronized void clear() { super.clear(); }
    public synchronized Iterator<E> iterator() { return new ArrayList<E>(this.snapshot()).iterator(); }
    private ArrayList<E> snapshot() { ArrayList<E> l = new ArrayList<>(); for (Iterator<E> it = super.iterator(); it.hasNext(); ) l.add(it.next()); return l; }
}
