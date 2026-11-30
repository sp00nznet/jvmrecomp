/* jvmrecomp classlib -- our own java.util.List (MIT). */
package java.util;

public interface List<E> extends Collection<E> {
    E get(int index);
    E set(int index, E element);
    void add(int index, E element);
    E remove(int index);
    int indexOf(Object o);
    int lastIndexOf(Object o);
    List<E> subList(int from, int to);

    default ListIterator<E> listIterator() { return listIterator(0); }
    /* by index, over get/set/add/remove */
    default ListIterator<E> listIterator(int index) {
        if (index < 0 || index > size()) throw new IndexOutOfBoundsException("Index: " + index);
        List<E> self = this;
        return new ListIterator<E>() {
            int cursor = index, last = -1;
            public boolean hasNext() { return cursor < self.size(); }
            public E next() {
                if (cursor >= self.size()) throw new NoSuchElementException();
                last = cursor;
                return self.get(cursor++);
            }
            public boolean hasPrevious() { return cursor > 0; }
            public E previous() {
                if (cursor <= 0) throw new NoSuchElementException();
                last = --cursor;
                return self.get(cursor);
            }
            public int nextIndex() { return cursor; }
            public int previousIndex() { return cursor - 1; }
            public void remove() {
                if (last < 0) throw new IllegalStateException();
                self.remove(last);
                if (last < cursor) cursor--;
                last = -1;
            }
            public void set(E e) { if (last < 0) throw new IllegalStateException(); self.set(last, e); }
            public void add(E e) { self.add(cursor++, e); last = -1; }
        };
    }

    /* SequencedCollection (Java 21) */
    default E getFirst() { if (isEmpty()) throw new NoSuchElementException(); return get(0); }
    default E getLast() { if (isEmpty()) throw new NoSuchElementException(); return get(size() - 1); }
    default E removeFirst() { if (isEmpty()) throw new NoSuchElementException(); return remove(0); }
    default E removeLast() { if (isEmpty()) throw new NoSuchElementException(); return remove(size() - 1); }
    default void addFirst(E e) { add(0, e); }
    default void addLast(E e) { add(e); }

    default void sort(Comparator<? super E> c) {
        Object[] a = toArray();
        Arrays.sort(a, (Comparator) c);
        for (int i = 0; i < a.length; i++) set(i, (E) a[i]);
    }

    static <E> List<E> of() { return Collections.emptyList(); }
    static <E> List<E> of(E e0) { return of((E[]) new Object[] { e0 }); }
    static <E> List<E> of(E e0, E e1) { return of((E[]) new Object[] { e0, e1 }); }
    static <E> List<E> of(E e0, E e1, E e2) { return of((E[]) new Object[] { e0, e1, e2 }); }
    static <E> List<E> of(E e0, E e1, E e2, E e3) { return of((E[]) new Object[] { e0, e1, e2, e3 }); }
    static <E> List<E> of(E e0, E e1, E e2, E e3, E e4) { return of((E[]) new Object[] { e0, e1, e2, e3, e4 }); }
    static <E> List<E> of(E e0, E e1, E e2, E e3, E e4, E e5) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5 }); }
    static <E> List<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6 }); }
    static <E> List<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6, E e7) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6, e7 }); }
    static <E> List<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6, e7, e8 }); }
    static <E> List<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6, e7, e8, e9 }); }
    static <E> List<E> of(E... es) {
        ArrayList<E> l = new ArrayList<>(es.length);
        for (E e : es) l.add(Objects.requireNonNull(e));
        return Collections.unmodifiableList(l);
    }
}
