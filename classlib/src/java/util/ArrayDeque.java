/* jvmrecomp classlib -- our own java.util.ArrayDeque (MIT): a growable ring. */
package java.util;

public class ArrayDeque<E> extends AbstractCollection<E> implements Deque<E> {
    private Object[] a;
    private int head, size;

    public ArrayDeque() { a = new Object[16]; }
    public ArrayDeque(int n) { a = new Object[Math.max(n, 1)]; }
    public ArrayDeque(Collection<? extends E> c) { this(c.size() + 1); addAll(c); }

    private void grow() {
        Object[] b = new Object[a.length * 2];
        for (int i = 0; i < size; i++) b[i] = a[(head + i) % a.length];
        a = b;
        head = 0;
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public void addFirst(E e) {
        if (e == null) throw new NullPointerException();
        if (size == a.length) grow();
        head = (head - 1 + a.length) % a.length;
        a[head] = e;
        size++;
    }
    public void addLast(E e) {
        if (e == null) throw new NullPointerException();
        if (size == a.length) grow();
        a[(head + size) % a.length] = e;
        size++;
    }
    public E pollFirst() {
        if (size == 0) return null;
        E e = (E) a[head];
        a[head] = null;
        head = (head + 1) % a.length;
        size--;
        return e;
    }
    public E pollLast() {
        if (size == 0) return null;
        int i = (head + size - 1) % a.length;
        E e = (E) a[i];
        a[i] = null;
        size--;
        return e;
    }
    public E peekFirst() { return size == 0 ? null : (E) a[head]; }
    public E peekLast() { return size == 0 ? null : (E) a[(head + size - 1) % a.length]; }
    public E removeFirst() { E e = pollFirst(); if (e == null) throw new NoSuchElementException(); return e; }
    public E removeLast() { E e = pollLast(); if (e == null) throw new NoSuchElementException(); return e; }

    public boolean add(E e) { addLast(e); return true; }
    public boolean offer(E e) { addLast(e); return true; }
    public E poll() { return pollFirst(); }
    public E peek() { return peekFirst(); }
    public void push(E e) { addFirst(e); }
    public E pop() { return removeFirst(); }

    public void clear() { for (int i = 0; i < a.length; i++) a[i] = null; head = size = 0; }

    public Iterator<E> iterator() {
        return new Iterator<E>() {
            int i;
            public boolean hasNext() { return i < size; }
            public E next() {
                if (i >= size) throw new NoSuchElementException();
                return (E) a[(head + i++) % a.length];
            }
        };
    }
}
