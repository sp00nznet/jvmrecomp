/* jvmrecomp classlib -- our own java.util.concurrent.atomic.DoubleAdder (MIT): one double under the monitor */
package java.util.concurrent.atomic;

public class DoubleAdder extends Number {
    private double v;
    public DoubleAdder() {}
    public synchronized void add(double x) { v += x; }
    public synchronized double sum() { return v; }
    public synchronized void reset() { v = 0; }
    public synchronized double sumThenReset() { double s = v; v = 0; return s; }
    public long longValue() { return (long) sum(); }
    public int intValue() { return (int) sum(); }
    public float floatValue() { return (float) sum(); }
    public double doubleValue() { return sum(); }
    public String toString() { return Double.toString(sum()); }
}
