/* jvmrecomp classlib -- the eager IntStream over a int[] (MIT). */
package java.util.stream;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.OptionalDouble;
import java.util.function.*;

final class IntStreamImpl implements IntStream {
    final int[] a;
    IntStreamImpl(int[] a) { this.a = a; }
    public Iterator<Integer> iterator() {
        ArrayList<Integer> l = new ArrayList<>(a.length);
        for (int v : a) l.add(v);
        return l.iterator();
    }
    public void close() {}
    public IntStream map(IntUnaryOperator f) {
        int[] r = new int[a.length];
        for (int i = 0; i < a.length; i++) r[i] = f.applyAsInt(a[i]);
        return new IntStreamImpl(r);
    }
    public IntStream filter(IntPredicate p) {
        int n = 0;
        int[] r = new int[a.length];
        for (int v : a) if (p.test(v)) r[n++] = v;
        return new IntStreamImpl(copy(r, 0, n));
    }
    public <U> Stream<U> mapToObj(IntFunction<? extends U> f) {
        ArrayList<U> l = new ArrayList<>(a.length);
        for (int v : a) l.add(f.apply(v));
        return new StreamImpl<U>(l);
    }
    public Stream<Integer> boxed() {
        ArrayList<Integer> l = new ArrayList<>(a.length);
        for (int v : a) l.add(v);
        return new StreamImpl<Integer>(l);
    }
    public IntStream distinct() {
        LinkedHashSet<Integer> s = new LinkedHashSet<>();
        for (int v : a) s.add(v);
        int[] r = new int[s.size()];
        int i = 0;
        for (Integer v : s) r[i++] = v;
        return new IntStreamImpl(r);
    }
    private static int[] copy(int[] a, int from, int to) {
        int[] r = new int[to - from];
        System.arraycopy(a, from, r, 0, r.length);
        return r;
    }
    public IntStream sorted() {
        ArrayList<Integer> l = new ArrayList<>(a.length);
        for (int v : a) l.add(v);
        l.sort(null);
        int[] r = new int[a.length];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return new IntStreamImpl(r);
    }
    public IntStream limit(long n) { return new IntStreamImpl(copy(a, 0, (int) Math.min(n, a.length))); }
    public IntStream skip(long n) { int k = (int) Math.min(n, a.length); return new IntStreamImpl(copy(a, k, a.length)); }
    public void forEach(IntConsumer c) { for (int v : a) c.accept(v); }
    public int[] toArray() { return copy(a, 0, a.length); }
    public int sum() { int s = 0; for (int v : a) s += v; return s; }
    public long count() { return a.length; }
    public OptionalDouble average() {
        if (a.length == 0) return OptionalDouble.empty();
        double s = 0;
        for (int v : a) s += v;
        return OptionalDouble.of(s / a.length);
    }
    public int reduce(int identity, IntBinaryOperator op) { int r = identity; for (int v : a) r = op.applyAsInt(r, v); return r; }
    public boolean anyMatch(IntPredicate p) { for (int v : a) if (p.test(v)) return true; return false; }
    public boolean allMatch(IntPredicate p) { for (int v : a) if (!p.test(v)) return false; return true; }
    public boolean noneMatch(IntPredicate p) { return !anyMatch(p); }
}
