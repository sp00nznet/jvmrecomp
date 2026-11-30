/* jvmrecomp classlib -- the eager DoubleStream over a double[] (MIT). */
package java.util.stream;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.OptionalDouble;
import java.util.function.*;

final class DoubleStreamImpl implements DoubleStream {
    final double[] a;
    DoubleStreamImpl(double[] a) { this.a = a; }
    public Iterator<Double> iterator() {
        ArrayList<Double> l = new ArrayList<>(a.length);
        for (double v : a) l.add(v);
        return l.iterator();
    }
    public void close() {}
    public DoubleStream map(DoubleUnaryOperator f) {
        double[] r = new double[a.length];
        for (int i = 0; i < a.length; i++) r[i] = f.applyAsDouble(a[i]);
        return new DoubleStreamImpl(r);
    }
    public DoubleStream filter(DoublePredicate p) {
        int n = 0;
        double[] r = new double[a.length];
        for (double v : a) if (p.test(v)) r[n++] = v;
        return new DoubleStreamImpl(copy(r, 0, n));
    }
    public <U> Stream<U> mapToObj(DoubleFunction<? extends U> f) {
        ArrayList<U> l = new ArrayList<>(a.length);
        for (double v : a) l.add(f.apply(v));
        return new StreamImpl<U>(l);
    }
    public Stream<Double> boxed() {
        ArrayList<Double> l = new ArrayList<>(a.length);
        for (double v : a) l.add(v);
        return new StreamImpl<Double>(l);
    }
    public DoubleStream distinct() {
        LinkedHashSet<Double> s = new LinkedHashSet<>();
        for (double v : a) s.add(v);
        double[] r = new double[s.size()];
        int i = 0;
        for (Double v : s) r[i++] = v;
        return new DoubleStreamImpl(r);
    }
    private static double[] copy(double[] a, int from, int to) {
        double[] r = new double[to - from];
        System.arraycopy(a, from, r, 0, r.length);
        return r;
    }
    public DoubleStream sorted() {
        ArrayList<Double> l = new ArrayList<>(a.length);
        for (double v : a) l.add(v);
        l.sort(null);
        double[] r = new double[a.length];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return new DoubleStreamImpl(r);
    }
    public DoubleStream limit(long n) { return new DoubleStreamImpl(copy(a, 0, (int) Math.min(n, a.length))); }
    public DoubleStream skip(long n) { int k = (int) Math.min(n, a.length); return new DoubleStreamImpl(copy(a, k, a.length)); }
    public void forEach(DoubleConsumer c) { for (double v : a) c.accept(v); }
    public double[] toArray() { return copy(a, 0, a.length); }
    public double sum() { double s = 0; for (double v : a) s += v; return s; }
    public long count() { return a.length; }
    public OptionalDouble average() {
        if (a.length == 0) return OptionalDouble.empty();
        double s = 0;
        for (double v : a) s += v;
        return OptionalDouble.of(s / a.length);
    }
    public double reduce(double identity, DoubleBinaryOperator op) { double r = identity; for (double v : a) r = op.applyAsDouble(r, v); return r; }
    public boolean anyMatch(DoublePredicate p) { for (double v : a) if (p.test(v)) return true; return false; }
    public boolean allMatch(DoublePredicate p) { for (double v : a) if (!p.test(v)) return false; return true; }
    public boolean noneMatch(DoublePredicate p) { return !anyMatch(p); }
}
