/* jvmrecomp classlib -- our own java.util.Collections (MIT).
 * ponytail: the unmodifiable wrappers return the collection itself. */
package java.util;

public final class Collections {
    private Collections() {}

    @SuppressWarnings("rawtypes") public static final List EMPTY_LIST = new ArrayList<>(0);
    @SuppressWarnings("rawtypes") public static final Set EMPTY_SET = new HashSet<>();
    @SuppressWarnings("rawtypes") public static final Map EMPTY_MAP = new HashMap<>();
    public static <T> Enumeration<T> emptyEnumeration() { return enumeration(new ArrayList<T>()); }
    public static <T> Enumeration<T> enumeration(Collection<T> c) {
        Iterator<T> it = c.iterator();
        return new Enumeration<T>() {
            public boolean hasMoreElements() { return it.hasNext(); }
            public T nextElement() { return it.next(); }
        };
    }
    public static <T> List<T> emptyList() { return new ArrayList<>(0); }
    public static <K, V> Map<K, V> emptyMap() { return new HashMap<>(); }
    public static <T> Set<T> emptySet() { return new HashSet<>(); }
    public static <T> List<T> unmodifiableList(List<? extends T> l) { return (List<T>) l; }
    public static <T> Set<T> unmodifiableSet(Set<? extends T> s) { return (Set<T>) s; }
    public static <K, V> Map<K, V> unmodifiableMap(Map<? extends K, ? extends V> m) { return (Map<K, V>) m; }

    public static <T> boolean addAll(Collection<? super T> c, T... es) {
        boolean changed = false;
        for (T e : es) changed |= c.add(e);
        return changed;
    }

    public static <E> Set<E> newSetFromMap(Map<E, Boolean> map) { return new HashSet<>(); }

    public static <T> void sort(List<T> l) { l.sort(null); }
    public static <T> void sort(List<T> l, Comparator<? super T> c) { l.sort(c); }

    public static void reverse(List<?> l) {
        List<Object> o = (List<Object>) l;
        for (int i = 0, j = o.size() - 1; i < j; i++, j--) { Object t = o.get(i); o.set(i, o.get(j)); o.set(j, t); }
    }
}
