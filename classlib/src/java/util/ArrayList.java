/* jvmrecomp classlib -- our own java.util.ArrayList (MIT). */
package java.util;

public class ArrayList<E> extends AbstractList<E> {
    private Object[] data;
    private int size;

    public ArrayList() { data = new Object[10]; }
    public ArrayList(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("Illegal Capacity: " + capacity);
        data = new Object[capacity];
    }
    public ArrayList(Collection<? extends E> c) { data = c.toArray(); size = data.length; }

    private void check(int i) {
        if (i < 0 || i >= size) throw new IndexOutOfBoundsException("Index " + i + " out of bounds for length " + size);
    }

    public void ensureCapacity(int min) {
        if (min > data.length) data = Arrays.copyOf(data, Math.max(min, data.length + (data.length >> 1) + 1));
    }

    public void trimToSize() { if (size < data.length) data = Arrays.copyOf(data, size); }
    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public E get(int i) { check(i); return (E) data[i]; }
    public E set(int i, E e) { check(i); E old = (E) data[i]; data[i] = e; return old; }

    public boolean add(E e) {
        modCount++;
        if (size == data.length) ensureCapacity(size + 1);
        data[size++] = e;
        return true;
    }

    public void add(int i, E e) {
        if (i < 0 || i > size) throw new IndexOutOfBoundsException("Index: " + i + ", Size: " + size);
        modCount++;
        if (size == data.length) ensureCapacity(size + 1);
        System.arraycopy(data, i, data, i + 1, size - i);
        data[i] = e;
        size++;
    }

    public E remove(int i) {
        check(i);
        modCount++;
        E old = (E) data[i];
        System.arraycopy(data, i + 1, data, i, size - i - 1);
        data[--size] = null;
        return old;
    }

    public boolean remove(Object o) {
        int i = indexOf(o);
        if (i < 0) return false;
        remove(i);
        return true;
    }

    public void clear() { modCount++; for (int i = 0; i < size; i++) data[i] = null; size = 0; }

    public boolean addAll(Collection<? extends E> c) {
        Object[] a = c.toArray();
        ensureCapacity(size + a.length);
        System.arraycopy(a, 0, data, size, a.length);
        size += a.length;
        modCount++;
        return a.length != 0;
    }

    public Object[] toArray() { return Arrays.copyOf(data, size); }

    public void sort(Comparator<? super E> c) {
        Arrays.sort((E[]) data, 0, size, c);
        modCount++;
    }
}
