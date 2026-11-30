/* jvmrecomp classlib -- our own java.util.Set (MIT). */
package java.util;

public interface Set<E> extends Collection<E> {
    static <E> Set<E> of(E e0) { return of((E[]) new Object[] { e0 }); }
    static <E> Set<E> of(E e0, E e1) { return of((E[]) new Object[] { e0, e1 }); }
    static <E> Set<E> of(E e0, E e1, E e2) { return of((E[]) new Object[] { e0, e1, e2 }); }
    static <E> Set<E> of(E e0, E e1, E e2, E e3) { return of((E[]) new Object[] { e0, e1, e2, e3 }); }
    static <E> Set<E> of(E e0, E e1, E e2, E e3, E e4) { return of((E[]) new Object[] { e0, e1, e2, e3, e4 }); }
    static <E> Set<E> of(E e0, E e1, E e2, E e3, E e4, E e5) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5 }); }
    static <E> Set<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6 }); }
    static <E> Set<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6, E e7) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6, e7 }); }
    static <E> Set<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6, e7, e8 }); }
    static <E> Set<E> of(E e0, E e1, E e2, E e3, E e4, E e5, E e6, E e7, E e8, E e9) { return of((E[]) new Object[] { e0, e1, e2, e3, e4, e5, e6, e7, e8, e9 }); }
    static <E> Set<E> of() { return new LinkedHashSet<>(); }
    static <E> Set<E> of(E... es) {
        LinkedHashSet<E> s = new LinkedHashSet<>();
        for (E e : es) s.add(Objects.requireNonNull(e));
        return Collections.unmodifiableSet(s);
    }
}
