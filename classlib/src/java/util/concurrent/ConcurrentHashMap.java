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
}
