/* jvmrecomp classlib -- our own java.util.LinkedHashMap (MIT): a HashMap that
 * iterates in insertion order. ponytail: no access-order mode. */
package java.util;

public class LinkedHashMap<K, V> extends HashMap<K, V> {
    static class LNode<K, V> extends HashMap.Node<K, V> {
        LNode<K, V> before, after;
        LNode(int h, K k, V v) { super(h, k, v); }
    }

    LNode<K, V> head, tail;

    public LinkedHashMap() { super(); }
    public LinkedHashMap(int initialCapacity) { super(initialCapacity); }
    public LinkedHashMap(int initialCapacity, float loadFactor) { super(initialCapacity, loadFactor); }
    public LinkedHashMap(Map<? extends K, ? extends V> m) { super(); putAll(m); }

    HashMap.Node<K, V> newNode(int h, K k, V v) { return new LNode<>(h, k, v); }

    void afterInsert(HashMap.Node<K, V> n) {
        LNode<K, V> e = (LNode<K, V>) n;
        if (tail == null) head = e; else { tail.after = e; e.before = tail; }
        tail = e;
    }

    void afterRemove(HashMap.Node<K, V> n) {
        LNode<K, V> e = (LNode<K, V>) n;
        if (e.before == null) head = e.after; else e.before.after = e.after;
        if (e.after == null) tail = e.before; else e.after.before = e.before;
        e.before = e.after = null;
    }

    void afterClear() { head = tail = null; }

    Iterator<Map.Entry<K, V>> entryIterator() {
        return new Iterator<Map.Entry<K, V>>() {
            LNode<K, V> next = head, last;
            int expected = modCount;
            public boolean hasNext() { return next != null; }
            public Map.Entry<K, V> next() {
                if (modCount != expected) throw new ConcurrentModificationException();
                if (next == null) throw new NoSuchElementException();
                last = next;
                next = next.after;
                return last;
            }
            public void remove() {
                if (last == null) throw new IllegalStateException();
                LinkedHashMap.this.remove(last.key);
                last = null;
                expected = modCount;
            }
        };
    }
}
