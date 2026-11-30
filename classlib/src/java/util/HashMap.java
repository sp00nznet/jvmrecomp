/* jvmrecomp classlib -- our own java.util.HashMap (MIT).
 *
 * Iteration order matches what Java programs observe from a HashMap: a
 * power-of-two table indexed by (h ^ h >>> 16) & (n - 1), new keys appended
 * at the end of their bin, and a resize at 3/4 load splitting each bin into
 * a low and a high half that keep their order. ponytail: bins never turn
 * into trees, so a bin of 8+ colliding keys may iterate differently. */
package java.util;

public class HashMap<K, V> extends AbstractMap<K, V> {
    static class Node<K, V> implements Map.Entry<K, V> {
        final int hash;
        final K key;
        V value;
        Node<K, V> next;
        Node(int hash, K key, V value) { this.hash = hash; this.key = key; this.value = value; }
        public K getKey() { return key; }
        public V getValue() { return value; }
        public V setValue(V v) { V old = value; value = v; return old; }
        public boolean equals(Object o) {
            return o instanceof Map.Entry<?, ?> e && Objects.equals(key, e.getKey()) && Objects.equals(value, e.getValue());
        }
        public int hashCode() { return Objects.hashCode(key) ^ Objects.hashCode(value); }
        public String toString() { return key + "=" + value; }
    }

    Node<K, V>[] table;
    int size;
    int threshold;
    transient int modCount;

    public HashMap() {}
    public HashMap(int initialCapacity) { this(initialCapacity, 0.75f); }
    public HashMap(int initialCapacity, float loadFactor) {
        if (initialCapacity < 0) throw new IllegalArgumentException("Illegal initial capacity: " + initialCapacity);
        threshold = tableSizeFor(initialCapacity);
    }
    public HashMap(Map<? extends K, ? extends V> m) {
        int s = m.size();
        if (s > 0) threshold = tableSizeFor((int) Math.ceil(s / 0.75));
        putAll(m);
    }

    static int tableSizeFor(int c) {
        int n = 1;
        while (n < c) n <<= 1;
        return Math.min(n, 1 << 30);
    }

    static int hash(Object key) {
        int h;
        return key == null ? 0 : (h = key.hashCode()) ^ (h >>> 16);
    }

    boolean keyEq(Object a, Object b) { return a == b || (a != null && a.equals(b)); }
    int hashOf(Object key) { return hash(key); }

    Node<K, V> newNode(int hash, K key, V value) { return new Node<>(hash, key, value); }
    void afterInsert(Node<K, V> n) {}
    void afterRemove(Node<K, V> n) {}

    final Node<K, V>[] resize() {
        Node<K, V>[] old = table;
        int oldCap = old == null ? 0 : old.length;
        int newCap;
        if (oldCap > 0) newCap = oldCap << 1;
        else if (threshold > 0) newCap = threshold;
        else newCap = 16;
        threshold = (int) (newCap * 0.75f);
        Node<K, V>[] t = (Node<K, V>[]) new Node[newCap];
        table = t;
        if (old != null) {
            for (int j = 0; j < oldCap; j++) {
                Node<K, V> e = old[j], loH = null, loT = null, hiH = null, hiT = null;
                while (e != null) {
                    Node<K, V> nx = e.next;
                    e.next = null;
                    if ((e.hash & oldCap) == 0) { if (loT == null) loH = e; else loT.next = e; loT = e; }
                    else { if (hiT == null) hiH = e; else hiT.next = e; hiT = e; }
                    e = nx;
                }
                t[j] = loH;
                t[j + oldCap] = hiH;
            }
        }
        return t;
    }

    final Node<K, V> getNode(Object key) {
        Node<K, V>[] t = table;
        if (t == null) return null;
        int h = hashOf(key);
        for (Node<K, V> e = t[(t.length - 1) & h]; e != null; e = e.next)
            if (e.hash == h && keyEq(key, e.key)) return e;
        return null;
    }

    public V get(Object key) { Node<K, V> e = getNode(key); return e == null ? null : e.value; }
    public boolean containsKey(Object key) { return getNode(key) != null; }
    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public V put(K key, V value) {
        Node<K, V>[] t = table;
        if (t == null) t = resize();
        int h = hashOf(key);
        int i = (t.length - 1) & h;
        Node<K, V> e = t[i], last = null;
        for (; e != null; last = e, e = e.next) {
            if (e.hash == h && keyEq(key, e.key)) { V old = e.value; e.value = value; return old; }
        }
        Node<K, V> n = newNode(h, key, value);
        if (last == null) t[i] = n; else last.next = n;
        afterInsert(n);
        modCount++;
        if (++size > threshold) resize();
        return null;
    }

    public V remove(Object key) {
        Node<K, V>[] t = table;
        if (t == null) return null;
        int h = hashOf(key);
        int i = (t.length - 1) & h;
        for (Node<K, V> e = t[i], prev = null; e != null; prev = e, e = e.next) {
            if (e.hash == h && keyEq(key, e.key)) {
                if (prev == null) t[i] = e.next; else prev.next = e.next;
                size--;
                modCount++;
                afterRemove(e);
                return e.value;
            }
        }
        return null;
    }

    public void clear() {
        if (table != null && size > 0) {
            for (int i = 0; i < table.length; i++) table[i] = null;
            size = 0;
            modCount++;
        }
        afterClear();
    }
    void afterClear() {}

    public boolean containsValue(Object v) {
        for (Iterator<Map.Entry<K, V>> it = entryIterator(); it.hasNext(); )
            if (Objects.equals(v, it.next().getValue())) return true;
        return false;
    }

    /* the order of iteration: bins in table order, each from its head */
    Iterator<Map.Entry<K, V>> entryIterator() {
        return new Iterator<Map.Entry<K, V>>() {
            Node<K, V> next = advance(null, -1), last;
            int bin = binOf(next);
            int expected = modCount;
            int binOf(Node<K, V> n) { return n == null ? -1 : (table.length - 1) & n.hash; }
            Node<K, V> advance(Node<K, V> n, int b) {
                if (n != null && n.next != null) return n.next;
                Node<K, V>[] t = table;
                if (t == null) return null;
                for (int i = b + 1; i < t.length; i++) if (t[i] != null) return t[i];
                return null;
            }
            public boolean hasNext() { return next != null; }
            public Map.Entry<K, V> next() {
                if (modCount != expected) throw new ConcurrentModificationException();
                if (next == null) throw new NoSuchElementException();
                last = next;
                next = advance(next, bin);
                bin = binOf(next);
                return last;
            }
            public void remove() {
                if (last == null) throw new IllegalStateException();
                HashMap.this.remove(last.key);
                last = null;
                expected = modCount;
            }
        };
    }

    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            public Iterator<Map.Entry<K, V>> iterator() { return entryIterator(); }
            public int size() { return size; }
            public void clear() { HashMap.this.clear(); }
        };
    }
}
