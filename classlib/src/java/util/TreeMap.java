/* jvmrecomp classlib -- our own java.util.TreeMap (MIT): keys and values in
 * two arrays kept sorted by the comparator (or natural order), found by
 * binary search.
 * ponytail: put/remove shift the arrays, O(n) (a red-black tree is
 * O(log n)); the sub-, head-, tail- and descending maps are copies, not
 * views. Swap in a tree when a program keeps large maps. */
package java.util;

public class TreeMap<K, V> extends AbstractMap<K, V> implements NavigableMap<K, V> {
    private final Comparator<? super K> comparator;
    private Object[] keys = new Object[8], vals = new Object[8];
    private int size, modCount;

    public TreeMap() { comparator = null; }
    public TreeMap(Comparator<? super K> comparator) { this.comparator = comparator; }
    public TreeMap(Map<? extends K, ? extends V> m) { comparator = null; putAll(m); }
    public TreeMap(SortedMap<K, ? extends V> m) { comparator = m.comparator(); putAll(m); }

    @SuppressWarnings("unchecked")
    private int cmp(Object a, Object b) {
        return comparator != null ? comparator.compare((K) a, (K) b) : ((Comparable<Object>) a).compareTo(b);
    }
    /* index of key, or -(insertion point) - 1 */
    private int find(Object key) {
        if (key == null && comparator == null) throw new NullPointerException();
        int lo = 0, hi = size - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int c = cmp(keys[mid], key);
            if (c < 0) lo = mid + 1; else if (c > 0) hi = mid - 1; else return mid;
        }
        return -(lo + 1);
    }
    @SuppressWarnings("unchecked") private K key(int i) { return (K) keys[i]; }
    @SuppressWarnings("unchecked") private V val(int i) { return (V) vals[i]; }
    private void removeAt(int i) {
        int n = size - i - 1;
        System.arraycopy(keys, i + 1, keys, i, n);
        System.arraycopy(vals, i + 1, vals, i, n);
        size--;
        keys[size] = vals[size] = null;
        modCount++;
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public boolean containsKey(Object key) { return find(key) >= 0; }
    public boolean containsValue(Object v) {
        for (int i = 0; i < size; i++) if (Objects.equals(v, vals[i])) return true;
        return false;
    }
    public V get(Object key) { int i = find(key); return i >= 0 ? val(i) : null; }
    public V put(K key, V value) {
        if (size == 0) cmp(key, key);   /* type and null check, as the JDK does */
        int i = find(key);
        if (i >= 0) { V old = val(i); vals[i] = value; return old; }
        i = -i - 1;
        if (size == keys.length) {
            keys = Arrays.copyOf(keys, size * 2);
            vals = Arrays.copyOf(vals, size * 2);
        }
        System.arraycopy(keys, i, keys, i + 1, size - i);
        System.arraycopy(vals, i, vals, i + 1, size - i);
        keys[i] = key;
        vals[i] = value;
        size++;
        modCount++;
        return null;
    }
    public V remove(Object key) {
        int i = find(key);
        if (i < 0) return null;
        V old = val(i);
        removeAt(i);
        return old;
    }
    public void clear() {
        Arrays.fill(keys, 0, size, null);
        Arrays.fill(vals, 0, size, null);
        size = 0;
        modCount++;
    }
    public Comparator<? super K> comparator() { return comparator; }

    /* ---- navigation ---- */
    private Map.Entry<K, V> entry(int i) { return i >= 0 && i < size ? new AbstractMap.SimpleImmutableEntry<K, V>(key(i), val(i)) : null; }
    private K keyOrNull(int i) { return i >= 0 && i < size ? key(i) : null; }
    private int lowerIdx(K k) { int i = find(k); return i >= 0 ? i - 1 : -i - 2; }
    private int floorIdx(K k) { int i = find(k); return i >= 0 ? i : -i - 2; }
    private int ceilingIdx(K k) { int i = find(k); return i >= 0 ? i : -i - 1; }
    private int higherIdx(K k) { int i = find(k); return i >= 0 ? i + 1 : -i - 1; }
    public K firstKey() { if (size == 0) throw new NoSuchElementException(); return key(0); }
    public K lastKey() { if (size == 0) throw new NoSuchElementException(); return key(size - 1); }
    public Map.Entry<K, V> firstEntry() { return entry(0); }
    public Map.Entry<K, V> lastEntry() { return entry(size - 1); }
    public Map.Entry<K, V> pollFirstEntry() { Map.Entry<K, V> e = entry(0); if (e != null) removeAt(0); return e; }
    public Map.Entry<K, V> pollLastEntry() { Map.Entry<K, V> e = entry(size - 1); if (e != null) removeAt(size - 1); return e; }
    public Map.Entry<K, V> lowerEntry(K k) { return entry(lowerIdx(k)); }
    public K lowerKey(K k) { return keyOrNull(lowerIdx(k)); }
    public Map.Entry<K, V> floorEntry(K k) { return entry(floorIdx(k)); }
    public K floorKey(K k) { return keyOrNull(floorIdx(k)); }
    public Map.Entry<K, V> ceilingEntry(K k) { return entry(ceilingIdx(k)); }
    public K ceilingKey(K k) { return keyOrNull(ceilingIdx(k)); }
    public Map.Entry<K, V> higherEntry(K k) { return entry(higherIdx(k)); }
    public K higherKey(K k) { return keyOrNull(higherIdx(k)); }

    /* ---- copies of ranges ---- */
    private TreeMap<K, V> range(int from, int to) {
        TreeMap<K, V> m = new TreeMap<>(comparator);
        int n = Math.max(0, to - from);
        m.keys = Arrays.copyOf(new Object[0], Math.max(8, n));
        m.vals = Arrays.copyOf(new Object[0], Math.max(8, n));
        if (n > 0) {
            System.arraycopy(keys, from, m.keys, 0, n);
            System.arraycopy(vals, from, m.vals, 0, n);
        }
        m.size = n;
        return m;
    }
    public NavigableMap<K, V> subMap(K from, boolean fi, K to, boolean ti) {
        if (cmp(from, to) > 0) throw new IllegalArgumentException("fromKey > toKey");
        return range(fi ? ceilingIdx(from) : higherIdx(from), (ti ? floorIdx(to) : lowerIdx(to)) + 1);
    }
    public NavigableMap<K, V> headMap(K to, boolean incl) { return range(0, (incl ? floorIdx(to) : lowerIdx(to)) + 1); }
    public NavigableMap<K, V> tailMap(K from, boolean incl) { return range(incl ? ceilingIdx(from) : higherIdx(from), size); }
    public SortedMap<K, V> subMap(K from, K to) { return subMap(from, true, to, false); }
    public SortedMap<K, V> headMap(K to) { return headMap(to, false); }
    public SortedMap<K, V> tailMap(K from) { return tailMap(from, true); }
    public NavigableMap<K, V> descendingMap() {
        TreeMap<K, V> m = new TreeMap<>(Collections.reverseOrder(comparator));
        for (int i = size - 1; i >= 0; i--) m.put(key(i), val(i));
        return m;
    }
    public NavigableSet<K> navigableKeySet() { return new TreeSet<K>(this, true); }
    public Set<K> keySet() { return navigableKeySet(); }
    public NavigableSet<K> descendingKeySet() { return descendingMap().navigableKeySet(); }

    /* ---- views in key order ---- */
    private abstract class Itr<T> implements Iterator<T> {
        int next, last = -1, expected = modCount;
        public boolean hasNext() { return next < size; }
        int advance() {
            if (expected != modCount) throw new ConcurrentModificationException();
            if (next >= size) throw new NoSuchElementException();
            last = next;
            return next++;
        }
        public void remove() {
            if (last < 0) throw new IllegalStateException();
            if (expected != modCount) throw new ConcurrentModificationException();
            removeAt(last);
            next = last;
            last = -1;
            expected = modCount;
        }
    }
    Iterator<K> keyIterator() { return new Itr<K>() { public K next() { return key(advance()); } }; }
    Iterator<K> descendingKeyIterator() {
        return new Iterator<K>() {
            int next = size - 1, last = -1, expected = modCount;
            public boolean hasNext() { return next >= 0; }
            public K next() {
                if (expected != modCount) throw new ConcurrentModificationException();
                if (next < 0) throw new NoSuchElementException();
                last = next;
                return key(next--);
            }
            public void remove() {
                if (last < 0) throw new IllegalStateException();
                removeAt(last);
                last = -1;
                expected = modCount;
            }
        };
    }
    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            public Iterator<Map.Entry<K, V>> iterator() {
                return new Itr<Map.Entry<K, V>>() {
                    public Map.Entry<K, V> next() {
                        int i = advance();
                        K k = key(i);
                        return new AbstractMap.SimpleEntry<K, V>(k, val(i)) {
                            public V setValue(V v) { super.setValue(v); return TreeMap.this.put(k, v); }
                        };
                    }
                };
            }
            public int size() { return size; }
            public void clear() { TreeMap.this.clear(); }
        };
    }
    public Collection<V> values() {
        return new AbstractCollection<V>() {
            public Iterator<V> iterator() { return new Itr<V>() { public V next() { return val(advance()); } }; }
            public int size() { return size; }
            public void clear() { TreeMap.this.clear(); }
        };
    }
    public Object clone() { return range(0, size); }
}
