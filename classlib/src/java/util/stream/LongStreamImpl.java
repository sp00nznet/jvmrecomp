/* jvmrecomp classlib -- the eager LongStream over a long[] (MIT). */
package java.util.stream;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.OptionalDouble;
import java.util.function.*;

final class LongStreamImpl implements LongStream {
    final long[] a;
    LongStreamImpl(long[] a) { this.a = a; }
    public Iterator<Long> iterator() {
        ArrayList<Long> l = new ArrayList<>(a.length);
        for (long v : a) l.add(v);
        return l.iterator();
    }
    public void close() {}
    public LongStream map(LongUnaryOperator f) {
        long[] r = new long[a.length];
        for (int i = 0; i < a.length; i++) r[i] = f.applyAsLong(a[i]);
        return new LongStreamImpl(r);
    }
    public LongStream filter(LongPredicate p) {
        int n = 0;
        long[] r = new long[a.length];
        for (long v : a) if (p.test(v)) r[n++] = v;
        return new LongStreamImpl(copy(r, 0, n));
    }
    public <U> Stream<U> mapToObj(LongFunction<? extends U> f) {
        ArrayList<U> l = new ArrayList<>(a.length);
        for (long v : a) l.add(f.apply(v));
        return new StreamImpl<U>(l);
    }
    public Stream<Long> boxed() {
        ArrayList<Long> l = new ArrayList<>(a.length);
        for (long v : a) l.add(v);
        return new StreamImpl<Long>(l);
    }
    public LongStream distinct() {
        LinkedHashSet<Long> s = new LinkedHashSet<>();
        for (long v : a) s.add(v);
        long[] r = new long[s.size()];
        int i = 0;
        for (Long v : s) r[i++] = v;
        return new LongStreamImpl(r);
    }
    private static long[] copy(long[] a, int from, int to) {
        long[] r = new long[to - from];
        System.arraycopy(a, from, r, 0, r.length);
        return r;
    }
    public LongStream sorted() {
        ArrayList<Long> l = new ArrayList<>(a.length);
        for (long v : a) l.add(v);
        l.sort(null);
        long[] r = new long[a.length];
        for (int i = 0; i < r.length; i++) r[i] = l.get(i);
        return new LongStreamImpl(r);
    }
    public LongStream limit(long n) { return new LongStreamImpl(copy(a, 0, (int) Math.min(n, a.length))); }
    public LongStream skip(long n) { int k = (int) Math.min(n, a.length); return new LongStreamImpl(copy(a, k, a.length)); }
    public void forEach(LongConsumer c) { for (long v : a) c.accept(v); }
    public long[] toArray() { return copy(a, 0, a.length); }
    public long sum() { long s = 0; for (long v : a) s += v; return s; }
    public long count() { return a.length; }
    public OptionalDouble average() {
        if (a.length == 0) return OptionalDouble.empty();
        double s = 0;
        for (long v : a) s += v;
        return OptionalDouble.of(s / a.length);
    }
    public long reduce(long identity, LongBinaryOperator op) { long r = identity; for (long v : a) r = op.applyAsLong(r, v); return r; }
    public boolean anyMatch(LongPredicate p) { for (long v : a) if (p.test(v)) return true; return false; }
    public boolean allMatch(LongPredicate p) { for (long v : a) if (!p.test(v)) return false; return true; }
    public boolean noneMatch(LongPredicate p) { return !anyMatch(p); }
}
