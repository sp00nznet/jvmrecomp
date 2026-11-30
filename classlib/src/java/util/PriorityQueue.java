/* jvmrecomp classlib -- our own java.util.PriorityQueue (MIT): a binary
 * min-heap in an array, ordered by the comparator or natural order. */
package java.util;

public class PriorityQueue<E> extends AbstractQueue<E> {
    private Object[] heap;
    private int size;
    private int modCount;
    private final Comparator<? super E> comparator;

    public PriorityQueue() { this(11, null); }
    public PriorityQueue(int initialCapacity) { this(initialCapacity, null); }
    public PriorityQueue(Comparator<? super E> comparator) { this(11, comparator); }
    public PriorityQueue(int initialCapacity, Comparator<? super E> comparator) {
        if (initialCapacity < 1) throw new IllegalArgumentException();
        heap = new Object[initialCapacity];
        this.comparator = comparator;
    }
    public PriorityQueue(Collection<? extends E> c) {
        this(Math.max(1, c.size()), null);
        for (E e : c) offer(e);
    }

    @SuppressWarnings("unchecked")
    private int cmp(Object a, Object b) {
        return comparator != null ? comparator.compare((E) a, (E) b) : ((Comparable<Object>) a).compareTo(b);
    }
    private void up(int i, Object x) {
        while (i > 0) {
            int p = (i - 1) >>> 1;
            if (cmp(x, heap[p]) >= 0) break;
            heap[i] = heap[p];
            i = p;
        }
        heap[i] = x;
    }
    private void down(int i, Object x) {
        int half = size >>> 1;
        while (i < half) {
            int c = 2 * i + 1, r = c + 1;
            if (r < size && cmp(heap[r], heap[c]) < 0) c = r;
            if (cmp(x, heap[c]) <= 0) break;
            heap[i] = heap[c];
            i = c;
        }
        heap[i] = x;
    }

    public boolean add(E e) { return offer(e); }
    public boolean offer(E e) {
        if (e == null) throw new NullPointerException();
        modCount++;
        if (size == heap.length) heap = Arrays.copyOf(heap, size < 64 ? size * 2 + 2 : size + (size >> 1));
        if (size == 0) { if (comparator == null) cmp(e, e); heap[0] = e; size = 1; }
        else up(size++, e);
        return true;
    }
    @SuppressWarnings("unchecked")
    public E peek() { return size == 0 ? null : (E) heap[0]; }
    @SuppressWarnings("unchecked")
    public E poll() {
        if (size == 0) return null;
        modCount++;
        E r = (E) heap[0];
        Object last = heap[--size];
        heap[size] = null;
        if (size > 0) down(0, last);
        return r;
    }
    private void removeAt(int i) {
        modCount++;
        Object last = heap[--size];
        heap[size] = null;
        if (i != size) {
            down(i, last);
            if (heap[i] == last) up(i, last);
        }
    }
    private int indexOf(Object o) {
        if (o != null) for (int i = 0; i < size; i++) if (o.equals(heap[i])) return i;
        return -1;
    }
    public boolean remove(Object o) {
        int i = indexOf(o);
        if (i < 0) return false;
        removeAt(i);
        return true;
    }
    public boolean contains(Object o) { return indexOf(o) >= 0; }
    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public void clear() { modCount++; for (int i = 0; i < size; i++) heap[i] = null; size = 0; }
    public Comparator<? super E> comparator() { return comparator; }
    public Object[] toArray() { return Arrays.copyOf(heap, size); }
    @SuppressWarnings("unchecked")
    public <T> T[] toArray(T[] a) {
        if (a.length < size) a = (T[]) java.lang.reflect.Array.newInstance(a.getClass().getComponentType(), size);
        System.arraycopy(heap, 0, a, 0, size);
        if (a.length > size) a[size] = null;
        return a;
    }
    /* heap order, as the JDK's */
    public Iterator<E> iterator() {
        return new Iterator<E>() {
            int i, last = -1, expected = modCount;
            public boolean hasNext() { return i < size; }
            @SuppressWarnings("unchecked")
            public E next() {
                if (expected != modCount) throw new ConcurrentModificationException();
                if (i >= size) throw new NoSuchElementException();
                last = i;
                return (E) heap[i++];
            }
            /* ponytail: when the moved last element sifts up past the hole it
             * is skipped (the JDK keeps a side list for it) */
            public void remove() {
                if (last < 0) throw new IllegalStateException();
                removeAt(last);
                i = last;
                last = -1;
                expected = modCount;
            }
        };
    }
}
