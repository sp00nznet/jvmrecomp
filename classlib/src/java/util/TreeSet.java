/* jvmrecomp classlib -- our own java.util.TreeSet (MIT): the keys of a TreeMap. */
package java.util;

public class TreeSet<E> extends AbstractSet<E> implements NavigableSet<E> {
    private static final Object PRESENT = new Object();
    private final TreeMap<E, Object> m;

    public TreeSet() { m = new TreeMap<>(); }
    public TreeSet(Comparator<? super E> comparator) { m = new TreeMap<>(comparator); }
    public TreeSet(Collection<? extends E> c) { this(); addAll(c); }
    public TreeSet(SortedSet<E> s) { this(s.comparator()); addAll(s); }
    /* the key set view of a map */
    TreeSet(TreeMap<E, ?> map, boolean view) { @SuppressWarnings("unchecked") TreeMap<E, Object> mm = (TreeMap<E, Object>) map; m = mm; }

    public int size() { return m.size(); }
    public boolean isEmpty() { return m.isEmpty(); }
    public boolean contains(Object o) { return m.containsKey(o); }
    public boolean add(E e) { return m.put(e, PRESENT) == null; }
    public boolean remove(Object o) { return m.remove(o) != null; }
    public void clear() { m.clear(); }
    public Iterator<E> iterator() { return m.keyIterator(); }
    public Iterator<E> descendingIterator() { return m.descendingKeyIterator(); }
    public Comparator<? super E> comparator() { return m.comparator(); }
    public E first() { return m.firstKey(); }
    public E last() { return m.lastKey(); }
    public E lower(E e) { return m.lowerKey(e); }
    public E floor(E e) { return m.floorKey(e); }
    public E ceiling(E e) { return m.ceilingKey(e); }
    public E higher(E e) { return m.higherKey(e); }
    public E pollFirst() { Map.Entry<E, ?> e = m.pollFirstEntry(); return e == null ? null : e.getKey(); }
    public E pollLast() { Map.Entry<E, ?> e = m.pollLastEntry(); return e == null ? null : e.getKey(); }
    /* ponytail: copies, as TreeMap's ranges are */
    public NavigableSet<E> descendingSet() { return new TreeSet<E>((TreeMap<E, Object>) m.descendingMap(), true); }
    public NavigableSet<E> subSet(E from, boolean fi, E to, boolean ti) { return new TreeSet<E>((TreeMap<E, Object>) m.subMap(from, fi, to, ti), true); }
    public NavigableSet<E> headSet(E to, boolean incl) { return new TreeSet<E>((TreeMap<E, Object>) m.headMap(to, incl), true); }
    public NavigableSet<E> tailSet(E from, boolean incl) { return new TreeSet<E>((TreeMap<E, Object>) m.tailMap(from, incl), true); }
    public SortedSet<E> subSet(E from, E to) { return subSet(from, true, to, false); }
    public SortedSet<E> headSet(E to) { return headSet(to, false); }
    public SortedSet<E> tailSet(E from) { return tailSet(from, true); }
    public Object clone() { return new TreeSet<E>(this); }
}
