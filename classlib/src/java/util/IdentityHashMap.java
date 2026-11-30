/* jvmrecomp classlib -- our own java.util.IdentityHashMap (MIT): keys
 * compared by ==. ponytail: a HashMap underneath, so its iteration order
 * isn't IdentityHashMap's. */
package java.util;

public class IdentityHashMap<K, V> extends HashMap<K, V> {
    public IdentityHashMap() { super(); }
    public IdentityHashMap(int expectedMaxSize) { super(expectedMaxSize); }

    boolean keyEq(Object a, Object b) { return a == b; }
    int hashOf(Object key) { int h = System.identityHashCode(key); return h ^ (h >>> 16); }
}
