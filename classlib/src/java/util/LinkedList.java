/* jvmrecomp classlib -- our own java.util.LinkedList (MIT): a doubly linked
 * list with a sentinel node; List, Deque and Queue. */
package java.util;

import java.util.function.Predicate;

public class LinkedList<E> extends AbstractList<E> implements List<E>, Deque<E> {
    private static final class Node<E> {
        E item;
        Node<E> prev, next;
        Node(E item) { this.item = item; }
    }
    private final Node<E> head = new Node<>(null);   /* sentinel: head.next is first */
    private int size;

    public LinkedList() { head.next = head.prev = head; }
    public LinkedList(Collection<? extends E> c) { this(); addAll(c); }

    private Node<E> node(int i) {
        if (i < 0 || i >= size) throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + size);
        Node<E> n;
        if (i < (size >> 1)) { n = head.next; while (i-- > 0) n = n.next; }
        else { n = head; for (int k = size - i; k > 0; k--) n = n.prev; }
        return n;
    }
    private void linkBefore(E e, Node<E> at) {
        Node<E> n = new Node<>(e);
        n.next = at;
        n.prev = at.prev;
        at.prev.next = n;
        at.prev = n;
        size++;
        modCount++;
    }
    private E unlink(Node<E> n) {
        n.prev.next = n.next;
        n.next.prev = n.prev;
        size--;
        modCount++;
        E e = n.item;
        n.item = null;
        n.prev = n.next = null;
        return e;
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public E get(int i) { return node(i).item; }
    public E set(int i, E e) { Node<E> n = node(i); E old = n.item; n.item = e; return old; }
    public boolean add(E e) { linkBefore(e, head); return true; }
    public void add(int i, E e) {
        if (i == size) linkBefore(e, head);
        else linkBefore(e, node(i));
    }
    public boolean addAll(Collection<? extends E> c) {
        Object[] a = c.toArray();
        for (Object o : a) linkBefore((E) o, head);
        return a.length != 0;
    }
    public E remove(int i) { return unlink(node(i)); }
    public boolean remove(Object o) {
        for (Node<E> n = head.next; n != head; n = n.next) if (Objects.equals(o, n.item)) { unlink(n); return true; }
        return false;
    }
    public boolean removeIf(Predicate<? super E> filter) {
        boolean any = false;
        for (Node<E> n = head.next; n != head; ) {
            Node<E> nx = n.next;
            if (filter.test(n.item)) { unlink(n); any = true; }
            n = nx;
        }
        return any;
    }
    public boolean removeAll(Collection<?> c) { return removeIf(c::contains); }
    public boolean retainAll(Collection<?> c) { return removeIf(e -> !c.contains(e)); }
    public void clear() {
        for (Node<E> n = head.next; n != head; ) { Node<E> nx = n.next; n.item = null; n.prev = n.next = null; n = nx; }
        head.next = head.prev = head;
        size = 0;
        modCount++;
    }
    public int indexOf(Object o) {
        int i = 0;
        for (Node<E> n = head.next; n != head; n = n.next, i++) if (Objects.equals(o, n.item)) return i;
        return -1;
    }
    public int lastIndexOf(Object o) {
        int i = size - 1;
        for (Node<E> n = head.prev; n != head; n = n.prev, i--) if (Objects.equals(o, n.item)) return i;
        return -1;
    }
    public boolean contains(Object o) { return indexOf(o) >= 0; }

    /* Deque / Queue */
    public void addFirst(E e) { linkBefore(e, head.next); }
    public void addLast(E e) { linkBefore(e, head); }
    public boolean offerFirst(E e) { addFirst(e); return true; }
    public boolean offerLast(E e) { addLast(e); return true; }
    public E getFirst() { if (size == 0) throw new NoSuchElementException(); return head.next.item; }
    public E getLast() { if (size == 0) throw new NoSuchElementException(); return head.prev.item; }
    public E removeFirst() { if (size == 0) throw new NoSuchElementException(); return unlink(head.next); }
    public E removeLast() { if (size == 0) throw new NoSuchElementException(); return unlink(head.prev); }
    public E pollFirst() { return size == 0 ? null : unlink(head.next); }
    public E pollLast() { return size == 0 ? null : unlink(head.prev); }
    public E peekFirst() { return size == 0 ? null : head.next.item; }
    public E peekLast() { return size == 0 ? null : head.prev.item; }
    public boolean offer(E e) { return add(e); }
    public E poll() { return pollFirst(); }
    public E peek() { return peekFirst(); }
    public E element() { return getFirst(); }
    public E remove() { return removeFirst(); }
    public void push(E e) { addFirst(e); }
    public E pop() { return removeFirst(); }
    public boolean removeFirstOccurrence(Object o) { return remove(o); }
    public boolean removeLastOccurrence(Object o) {
        for (Node<E> n = head.prev; n != head; n = n.prev) if (Objects.equals(o, n.item)) { unlink(n); return true; }
        return false;
    }

    public Object[] toArray() {
        Object[] a = new Object[size];
        int i = 0;
        for (Node<E> n = head.next; n != head; n = n.next) a[i++] = n.item;
        return a;
    }
    @SuppressWarnings("unchecked")
    public <T> T[] toArray(T[] a) {
        if (a.length < size) a = (T[]) java.lang.reflect.Array.newInstance(a.getClass().getComponentType(), size);
        int i = 0;
        for (Node<E> n = head.next; n != head; n = n.next) a[i++] = (T) n.item;
        if (a.length > size) a[size] = null;
        return a;
    }

    public Iterator<E> iterator() { return listIterator(0); }
    public ListIterator<E> listIterator() { return listIterator(0); }
    public ListIterator<E> listIterator(int index) {
        if (index < 0 || index > size) throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        return new ListIterator<E>() {
            Node<E> next = index == size ? head : node(index), last;
            int nextIndex = index, expected = modCount;
            private void check() { if (expected != modCount) throw new ConcurrentModificationException(); }
            public boolean hasNext() { return nextIndex < size; }
            public E next() {
                check();
                if (nextIndex >= size) throw new NoSuchElementException();
                last = next;
                next = next.next;
                nextIndex++;
                return last.item;
            }
            public boolean hasPrevious() { return nextIndex > 0; }
            public E previous() {
                check();
                if (nextIndex <= 0) throw new NoSuchElementException();
                next = next.prev;
                last = next;
                nextIndex--;
                return last.item;
            }
            public int nextIndex() { return nextIndex; }
            public int previousIndex() { return nextIndex - 1; }
            public void remove() {
                check();
                if (last == null) throw new IllegalStateException();
                if (next == last) next = last.next; else nextIndex--;
                unlink(last);
                last = null;
                expected = modCount;
            }
            public void set(E e) { if (last == null) throw new IllegalStateException(); check(); last.item = e; }
            public void add(E e) {
                check();
                last = null;
                linkBefore(e, next);
                nextIndex++;
                expected = modCount;
            }
        };
    }
    public Iterator<E> descendingIterator() {
        return new Iterator<E>() {
            Node<E> n = head.prev, last;
            public boolean hasNext() { return n != head; }
            public E next() { if (n == head) throw new NoSuchElementException(); last = n; n = n.prev; return last.item; }
            public void remove() { if (last == null) throw new IllegalStateException(); unlink(last); last = null; }
        };
    }
    public Object clone() { return new LinkedList<E>(this); }
}
