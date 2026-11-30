/* jvmrecomp classlib -- our own java.util.concurrent.ConcurrentHashMap (MIT).
 * ponytail: a HashMap whose operations hold its monitor (iteration order may
 * differ from the JDK's table, and iteration isn't safe against concurrent
 * writers; the JDK's is weakly consistent). Striped or lock-free when
 * profiling or a race asks. */
package java.util.concurrent;

import java.util.HashMap;
import java.util.Map;

public class ConcurrentHashMap<K, V> extends HashMap<K, V> {
    public ConcurrentHashMap() { super(); }
    public ConcurrentHashMap(int initialCapacity) { super(initialCapacity); }
    public ConcurrentHashMap(Map<? extends K, ? extends V> m) { super(m); }

    public synchronized V put(K key, V value) {
        if (key == null || value == null) throw new NullPointerException();
        return super.put(key, value);
    }
    public synchronized V putIfAbsent(K key, V value) {
        if (key == null || value == null) throw new NullPointerException();
        V old = super.get(key);
        if (old == null) super.put(key, value);
        return old;
    }
    public synchronized V get(Object key) { return super.get(key); }
    public synchronized boolean containsKey(Object key) { return super.containsKey(key); }
    public synchronized V remove(Object key) { return super.remove(key); }
    public synchronized int size() { return super.size(); }
    public synchronized boolean isEmpty() { return super.isEmpty(); }
    public synchronized void clear() { super.clear(); }
    public synchronized boolean containsValue(Object v) { return super.containsValue(v); }

    public static <K> KeySetView<K, Boolean> newKeySet() { return new KeySetView<>(new ConcurrentHashMap<K, Boolean>()); }
    public static <K> KeySetView<K, Boolean> newKeySet(int initialCapacity) { return newKeySet(); }

    /* a set over the map's keys (newKeySet); iteration is a snapshot */
    public static class KeySetView<K, V> extends java.util.AbstractSet<K> {
        private final ConcurrentHashMap<K, Boolean> map;
        KeySetView(ConcurrentHashMap<K, Boolean> map) { this.map = map; }
        public boolean add(K k) { return map.putIfAbsent(k, Boolean.TRUE) == null; }
        public boolean remove(Object o) { return map.remove(o) != null; }
        public boolean contains(Object o) { return map.containsKey(o); }
        public int size() { return map.size(); }
        public void clear() { map.clear(); }
        public java.util.Iterator<K> iterator() {
            java.util.ArrayList<K> l;
            synchronized (map) { l = new java.util.ArrayList<>(map.keySet()); }
            java.util.Iterator<K> it = l.iterator();
            return new java.util.Iterator<K>() {
                K last;
                public boolean hasNext() { return it.hasNext(); }
                public K next() { return last = it.next(); }
                public void remove() { map.remove(last); }
            };
        }
    }
}
