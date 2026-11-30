/* jvmrecomp classlib -- our own java.util.concurrent.atomic.AtomicLong (MIT).
 * ponytail: read-modify-writes hold the object's monitor. */
package java.util.concurrent.atomic;

public class AtomicLong extends Number {
    private volatile long v;
    public AtomicLong() {}
    public AtomicLong(long v) { this.v = v; }
    public long get() { return v; }
    public void set(long n) { v = n; }
    public void lazySet(long n) { v = n; }
    public synchronized long incrementAndGet() { return ++v; }
    public synchronized long decrementAndGet() { return --v; }
    public synchronized long getAndIncrement() { return v++; }
    public synchronized long getAndDecrement() { return v--; }
    public synchronized long addAndGet(long d) { return v += d; }
    public synchronized long getAndAdd(long d) { long o = v; v += d; return o; }
    public synchronized long getAndSet(long n) { long o = v; v = n; return o; }
    public synchronized boolean compareAndSet(long e, long n) { if (v != e) return false; v = n; return true; }
    public int intValue() { return (int) v; }
    public long longValue() { return v; }
    public float floatValue() { return v; }
    public double doubleValue() { return v; }
    public String toString() { return Long.toString(v); }
}
