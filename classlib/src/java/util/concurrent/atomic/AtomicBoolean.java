/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicBoolean (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent.atomic;

public class AtomicBoolean {
    private boolean v;
    public AtomicBoolean() {}
    public AtomicBoolean(boolean v) { this.v = v; }
    public boolean get() { return v; }
    public void set(boolean n) { v = n; }
    public boolean getAndSet(boolean n) { boolean o = v; v = n; return o; }
    public boolean compareAndSet(boolean e, boolean n) { if (v != e) return false; v = n; return true; }
    public String toString() { return Boolean.toString(v); }
}
