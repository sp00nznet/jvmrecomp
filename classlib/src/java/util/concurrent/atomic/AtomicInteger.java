/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicInteger (MIT).
 * ponytail: read-modify-writes hold the object's monitor; CPU atomics
 * (intrinsics for lock xadd / cmpxchg) when profiling asks. */
package java.util.concurrent.atomic;

public class AtomicInteger extends Number {
    private volatile int v;
    public AtomicInteger() {}
    public AtomicInteger(int v) { this.v = v; }
    public int get() { return v; }
    public void set(int n) { v = n; }
    public void lazySet(int n) { v = n; }
    public synchronized int incrementAndGet() { return ++v; }
    public synchronized int decrementAndGet() { return --v; }
    public synchronized int getAndIncrement() { return v++; }
    public synchronized int getAndDecrement() { return v--; }
    public synchronized int addAndGet(int d) { return v += d; }
    public synchronized int getAndAdd(int d) { int o = v; v += d; return o; }
    public synchronized int getAndSet(int n) { int o = v; v = n; return o; }
    public synchronized boolean compareAndSet(int e, int n) { if (v != e) return false; v = n; return true; }
    public int intValue() { return v; }
    public long longValue() { return v; }
    public float floatValue() { return v; }
    public double doubleValue() { return v; }
    public String toString() { return Integer.toString(v); }
}
