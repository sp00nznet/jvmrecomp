/* jvmrecomp classlib -- our own java.util.concurrent.atomic.LongAdder (MIT): one long under the monitor */
package java.util.concurrent.atomic;

public class LongAdder extends Number {
    private long v;
    public LongAdder() {}
    public synchronized void add(long x) { v += x; }
    public void increment() { add(1); }
    public void decrement() { add(-1); }
    public synchronized long sum() { return v; }
    public synchronized void reset() { v = 0; }
    public synchronized long sumThenReset() { long s = v; v = 0; return s; }
    public long longValue() { return sum(); }
    public int intValue() { return (int) sum(); }
    public float floatValue() { return sum(); }
    public double doubleValue() { return sum(); }
    public String toString() { return Long.toString(sum()); }
}
