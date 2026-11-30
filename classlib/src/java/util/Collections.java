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

    public static <T> List<T> singletonList(T o) { ArrayList<T> l = new ArrayList<>(1); l.add(o); return l; }
    public static <T> Set<T> singleton(T o) { HashSet<T> s = new HashSet<>(); s.add(o); return s; }

    @SuppressWarnings("unchecked")
    public static <T> int binarySearch(List<? extends T> l, T key) {
        int lo = 0, hi = l.size() - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int c = ((Comparable<? super T>) l.get(mid)).compareTo(key);
            if (c < 0) lo = mid + 1; else if (c > 0) hi = mid - 1; else return mid;
        }
        return -(lo + 1);
    }
    public static <T> T min(Collection<? extends T> c, Comparator<? super T> cmp) {
        Iterator<? extends T> it = c.iterator();
        T m = it.next();
        while (it.hasNext()) { T x = it.next(); if (cmp.compare(x, m) < 0) m = x; }
        return m;
    }
    public static <T> T max(Collection<? extends T> c, Comparator<? super T> cmp) {
        Iterator<? extends T> it = c.iterator();
        T m = it.next();
        while (it.hasNext()) { T x = it.next(); if (cmp.compare(x, m) > 0) m = x; }
        return m;
    }
    /* the JDK's walk: swap i-1 with a random j in [0, i) from the end */
    public static void shuffle(List<?> l, Random r) {
        List<Object> o = (List<Object>) l;
        for (int i = o.size(); i > 1; i--) { int j = r.nextInt(i); Object t = o.get(i - 1); o.set(i - 1, o.get(j)); o.set(j, t); }
    }

    /* every call under the wrapper's monitor; iterate inside synchronized (list), as the JDK says */
    public static <T> List<T> synchronizedList(List<T> l) { return new SyncList<>(l); }
    static final class SyncList<E> extends AbstractList<E> {
        private final List<E> l;
        SyncList(List<E> l) { if (l == null) throw new NullPointerException(); this.l = l; }
        public synchronized E get(int i) { return l.get(i); }
        public synchronized E set(int i, E e) { return l.set(i, e); }
        public synchronized void add(int i, E e) { l.add(i, e); }
        public synchronized boolean add(E e) { return l.add(e); }
        public synchronized E remove(int i) { return l.remove(i); }
        public synchronized boolean remove(Object o) { return l.remove(o); }
        public synchronized int size() { return l.size(); }
        public synchronized boolean isEmpty() { return l.isEmpty(); }
        public synchronized boolean contains(Object o) { return l.contains(o); }
        public synchronized int indexOf(Object o) { return l.indexOf(o); }
        public synchronized void clear() { l.clear(); }
        public synchronized Object[] toArray() { return l.toArray(); }
        public synchronized <T> T[] toArray(T[] a) { return l.toArray(a); }
        public synchronized boolean equals(Object o) { return o == this || l.equals(o); }
        public synchronized int hashCode() { return l.hashCode(); }
        public synchronized String toString() { return l.toString(); }
        public Iterator<E> iterator() { return l.iterator(); }
    }

    @SuppressWarnings("unchecked")
    public static <T> Comparator<T> reverseOrder() { return (a, b) -> ((Comparable<Object>) b).compareTo(a); }
    public static <T> Comparator<T> reverseOrder(Comparator<T> c) {
        if (c == null) return reverseOrder();
        return (a, b) -> c.compare(b, a);
    }
    public static <K, V> SortedMap<K, V> unmodifiableSortedMap(SortedMap<K, ? extends V> m) { return (SortedMap<K, V>) m; }
    public static boolean disjoint(Collection<?> a, Collection<?> b) {
        for (Object o : a) if (b.contains(o)) return false;
        return true;
    }
}
