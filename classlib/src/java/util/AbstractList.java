/* jvmrecomp classlib -- our own java.util.AbstractList (MIT). */
package java.util;

public abstract class AbstractList<E> extends AbstractCollection<E> implements List<E> {
    protected transient int modCount;

    protected AbstractList() {}

    public abstract E get(int index);

    public boolean add(E e) { add(size(), e); return true; }
    public E set(int index, E e) { throw new UnsupportedOperationException("set"); }
    public void add(int index, E e) { throw new UnsupportedOperationException("add"); }
    public E remove(int index) { throw new UnsupportedOperationException("remove"); }

    public int indexOf(Object o) {
        for (int i = 0, n = size(); i < n; i++) if (Objects.equals(o, get(i))) return i;
        return -1;
    }

    public int lastIndexOf(Object o) {
        for (int i = size() - 1; i >= 0; i--) if (Objects.equals(o, get(i))) return i;
        return -1;
    }

    public boolean contains(Object o) { return indexOf(o) >= 0; }

    public void clear() { for (int i = size() - 1; i >= 0; i--) remove(i); }

    public Iterator<E> iterator() { return new Itr(); }

    private class Itr implements Iterator<E> {
        int next, last = -1;
        public boolean hasNext() { return next < size(); }
        public E next() {
            if (next >= size()) throw new NoSuchElementException();
            last = next;
            return get(next++);
        }
        public void remove() {
            if (last < 0) throw new IllegalStateException();
            AbstractList.this.remove(last);
            next = last;
            last = -1;
        }
    }

    /* ponytail: a copy, not a view; writes to it never reach this list */
    public List<E> subList(int from, int to) {
        ArrayList<E> l = new ArrayList<>(to - from);
        for (int i = from; i < to; i++) l.add(get(i));
        return l;
    }

    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof List)) return false;
        List<?> l = (List<?>) o;
        if (l.size() != size()) return false;
        for (int i = 0; i < size(); i++) if (!Objects.equals(get(i), l.get(i))) return false;
        return true;
    }

    public int hashCode() {
        int h = 1;
        for (int i = 0; i < size(); i++) { E e = get(i); h = 31 * h + (e == null ? 0 : e.hashCode()); }
        return h;
    }
}
