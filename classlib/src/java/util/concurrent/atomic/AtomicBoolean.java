/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicBoolean (MIT).
 * ponytail: read-modify-writes hold the object's monitor. */
package java.util.concurrent.atomic;

public class AtomicBoolean {
    private volatile boolean v;
    public AtomicBoolean() {}
    public AtomicBoolean(boolean v) { this.v = v; }
    public boolean get() { return v; }
    public void set(boolean n) { v = n; }
    public void lazySet(boolean n) { v = n; }
    public synchronized boolean getAndSet(boolean n) { boolean o = v; v = n; return o; }
    public synchronized boolean compareAndSet(boolean e, boolean n) { if (v != e) return false; v = n; return true; }
    public String toString() { return Boolean.toString(v); }
}
