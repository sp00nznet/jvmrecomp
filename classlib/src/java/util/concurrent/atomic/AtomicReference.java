/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicReference (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent.atomic;

public class AtomicReference<V> {
    private V v;
    public AtomicReference() {}
    public AtomicReference(V v) { this.v = v; }
    public V get() { return v; }
    public void set(V n) { v = n; }
    public V getAndSet(V n) { V o = v; v = n; return o; }
    public boolean compareAndSet(V e, V n) { if (v != e) return false; v = n; return true; }
    public String toString() { return String.valueOf(v); }
}
