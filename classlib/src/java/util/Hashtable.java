/* jvmrecomp classlib -- our own java.util.Hashtable (MIT).
 * ponytail: a HashMap underneath (not Dictionary), so its iteration order
 * isn't Hashtable's; nulls are refused as Hashtable does. */
package java.util;

public class Hashtable<K, V> extends HashMap<K, V> {
    public Hashtable() { super(11); }
    public Hashtable(int initialCapacity) { super(initialCapacity); }

    public V put(K key, V value) {
        if (key == null || value == null) throw new NullPointerException();
        return super.put(key, value);
    }
}
