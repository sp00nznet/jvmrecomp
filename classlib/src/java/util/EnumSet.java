/* jvmrecomp classlib -- our own java.util.EnumSet (MIT): a flag per
 * constant of the enum, iterated in ordinal order. */
package java.util;

@SuppressWarnings("unchecked")
public class EnumSet<E extends Enum<E>> extends AbstractSet<E> implements Cloneable {
    final Class<E> type;
    final Enum<?>[] universe;
    final boolean[] present;
    int size;

    EnumSet(Class<E> type) {
        this.type = type;
        Object[] u = type.getEnumConstants();
        universe = new Enum<?>[u == null ? 0 : u.length];
        for (int i = 0; i < universe.length; i++) universe[i] = (Enum<?>) u[i];
        present = new boolean[universe.length];
    }

    public static <E extends Enum<E>> EnumSet<E> noneOf(Class<E> type) { return new EnumSet<>(type); }
    public static <E extends Enum<E>> EnumSet<E> allOf(Class<E> type) {
        EnumSet<E> s = new EnumSet<>(type);
        for (int i = 0; i < s.present.length; i++) s.present[i] = true;
        s.size = s.present.length;
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> of(E e) { EnumSet<E> s = noneOf(e.getDeclaringClass()); s.add(e); return s; }
    public static <E extends Enum<E>> EnumSet<E> of(E a, E b) { EnumSet<E> s = of(a); s.add(b); return s; }
    public static <E extends Enum<E>> EnumSet<E> of(E a, E b, E c) { EnumSet<E> s = of(a, b); s.add(c); return s; }
    public static <E extends Enum<E>> EnumSet<E> of(E a, E b, E c, E d) { EnumSet<E> s = of(a, b, c); s.add(d); return s; }
    public static <E extends Enum<E>> EnumSet<E> of(E a, E b, E c, E d, E e) { EnumSet<E> s = of(a, b, c, d); s.add(e); return s; }
    @SafeVarargs
    public static <E extends Enum<E>> EnumSet<E> of(E first, E... rest) {
        EnumSet<E> s = of(first);
        for (E e : rest) s.add(e);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> range(E from, E to) {
        EnumSet<E> s = noneOf(from.getDeclaringClass());
        for (int i = from.ordinal(); i <= to.ordinal(); i++) s.add((E) s.universe[i]);
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> copyOf(EnumSet<E> o) { return o.clone(); }
    public static <E extends Enum<E>> EnumSet<E> copyOf(Collection<E> c) {
        if (c instanceof EnumSet) return ((EnumSet<E>) c).clone();
        Iterator<E> it = c.iterator();
        if (!it.hasNext()) throw new IllegalArgumentException("Collection is empty");
        EnumSet<E> s = of(it.next());
        while (it.hasNext()) s.add(it.next());
        return s;
    }
    public static <E extends Enum<E>> EnumSet<E> complementOf(EnumSet<E> o) {
        EnumSet<E> s = noneOf(o.type);
        for (int i = 0; i < s.present.length; i++) if (!o.present[i]) { s.present[i] = true; s.size++; }
        return s;
    }

    public int size() { return size; }
    public boolean contains(Object o) {
        if (!(o instanceof Enum<?> e) || e.getDeclaringClass() != type) return false;
        return present[e.ordinal()];
    }
    public boolean add(E e) {
        if (e == null) throw new NullPointerException();
        if (e.getDeclaringClass() != type) throw new ClassCastException(e.getClass() + " != " + type);
        if (present[e.ordinal()]) return false;
        present[e.ordinal()] = true;
        size++;
        return true;
    }
    public boolean remove(Object o) {
        if (!contains(o)) return false;
        present[((Enum<?>) o).ordinal()] = false;
        size--;
        return true;
    }
    public void clear() { for (int i = 0; i < present.length; i++) present[i] = false; size = 0; }
    public Iterator<E> iterator() {
        return new Iterator<E>() {
            int next = advance(0), last = -1;
            int advance(int i) { while (i < present.length && !present[i]) i++; return i; }
            public boolean hasNext() { return next < present.length; }
            public E next() {
                if (next >= present.length) throw new NoSuchElementException();
                last = next;
                next = advance(next + 1);
                return (E) universe[last];
            }
            public void remove() {
                if (last < 0) throw new IllegalStateException();
                if (present[last]) { present[last] = false; size--; }
                last = -1;
            }
        };
    }
    public EnumSet<E> clone() {
        EnumSet<E> s = new EnumSet<>(type);
        System.arraycopy(present, 0, s.present, 0, present.length);
        s.size = size;
        return s;
    }
}
