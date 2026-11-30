/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicLong (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent.atomic;

public class AtomicLong extends Number {
    private long v;
    public AtomicLong() {}
    public AtomicLong(long v) { this.v = v; }
    public long get() { return v; }
    public void set(long n) { v = n; }
    public long incrementAndGet() { return ++v; }
    public long decrementAndGet() { return --v; }
    public long getAndIncrement() { return v++; }
    public long getAndDecrement() { return v--; }
    public long addAndGet(long d) { return v += d; }
    public long getAndAdd(long d) { long o = v; v += d; return o; }
    public long getAndSet(long n) { long o = v; v = n; return o; }
    public boolean compareAndSet(long e, long n) { if (v != e) return false; v = n; return true; }
    public int intValue() { return (int) v; }
    public long longValue() { return v; }
    public float floatValue() { return v; }
    public double doubleValue() { return v; }
    public String toString() { return Long.toString(v); }
}
