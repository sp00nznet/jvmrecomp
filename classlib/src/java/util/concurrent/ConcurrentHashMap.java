/* jvmrecomp classlib -- our own java.util.concurrent.ConcurrentHashMap (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent;

import java.util.HashMap;
import java.util.Map;

/* ponytail: a HashMap (iteration order may differ from the JDK's table) */
public class ConcurrentHashMap<K, V> extends HashMap<K, V> {
    public ConcurrentHashMap() { super(); }
    public ConcurrentHashMap(int initialCapacity) { super(initialCapacity); }
    public ConcurrentHashMap(Map<? extends K, ? extends V> m) { super(m); }

    public V put(K key, V value) {
        if (key == null || value == null) throw new NullPointerException();
        return super.put(key, value);
    }
}
