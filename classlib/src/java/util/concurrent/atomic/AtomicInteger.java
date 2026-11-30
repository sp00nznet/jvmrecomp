/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicInteger (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent.atomic;

public class AtomicInteger extends Number {
    private int v;
    public AtomicInteger() {}
    public AtomicInteger(int v) { this.v = v; }
    public int get() { return v; }
    public void set(int n) { v = n; }
    public int incrementAndGet() { return ++v; }
    public int decrementAndGet() { return --v; }
    public int getAndIncrement() { return v++; }
    public int getAndDecrement() { return v--; }
    public int addAndGet(int d) { return v += d; }
    public int getAndAdd(int d) { int o = v; v += d; return o; }
    public int getAndSet(int n) { int o = v; v = n; return o; }
    public boolean compareAndSet(int e, int n) { if (v != e) return false; v = n; return true; }
    public int intValue() { return v; }
    public long longValue() { return v; }
    public float floatValue() { return v; }
    public double doubleValue() { return v; }
    public String toString() { return Integer.toString(v); }
}
