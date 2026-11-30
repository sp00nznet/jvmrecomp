/* jvmrecomp classlib -- our own java.util.EnumMap (MIT): a LinkedHashMap
 * kept in ordinal order (entries re-sorted on insert of a new key).
 * ponytail: put of a new key is O(n). */
package java.util;

public class EnumMap<K extends Enum<K>, V> extends LinkedHashMap<K, V> {
    private final Class<K> type;
    public EnumMap(Class<K> type) { this.type = type; }
    public EnumMap(EnumMap<K, ? extends V> m) { this.type = m.type; putAll(m); }
    public V put(K key, V value) {
        if (key == null) throw new NullPointerException();
        if (containsKey(key)) return super.put(key, value);
        ArrayList<Map.Entry<K, V>> later = new ArrayList<>();
        for (Map.Entry<K, V> e : entrySet()) if (e.getKey().ordinal() > key.ordinal()) later.add(e);
        for (Map.Entry<K, V> e : later) super.remove(e.getKey());
        super.put(key, value);
        for (Map.Entry<K, V> e : later) super.put(e.getKey(), e.getValue());
        return null;
    }
}
