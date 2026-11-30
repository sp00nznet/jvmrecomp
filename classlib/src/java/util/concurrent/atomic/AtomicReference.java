/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicReference (MIT).
 * ponytail: read-modify-writes hold the object's monitor. */
package java.util.concurrent.atomic;

public class AtomicReference<V> {
    private volatile V v;
    public AtomicReference() {}
    public AtomicReference(V v) { this.v = v; }
    public V get() { return v; }
    public void set(V n) { v = n; }
    public void lazySet(V n) { v = n; }
    public synchronized V getAndSet(V n) { V o = v; v = n; return o; }
    public synchronized boolean compareAndSet(V e, V n) { if (v != e) return false; v = n; return true; }
    public String toString() { return String.valueOf(v); }
}
