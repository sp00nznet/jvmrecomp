/* jvmrecomp classlib -- the eager, list-backed Stream behind our
 * Collection.stream() and Stream.of (MIT). ponytail: every stage runs at
 * once over an ArrayList (no laziness, no parallelism); infinite streams
 * (iterate/generate) aren't supported. */
package java.util.stream;

import java.util.*;
import java.util.function.*;

public final class StreamImpl<T> implements Stream<T> {
    final ArrayList<T> items;
    private ArrayList<Runnable> closers;

    StreamImpl(ArrayList<T> items) { this.items = items; }
    public static <T> Stream<T> of(Collection<? extends T> c) { return new StreamImpl<T>(new ArrayList<T>(c)); }
    @SuppressWarnings("unchecked")
    static <T> Stream<T> ofArray(Object[] a) {
        ArrayList<T> l = new ArrayList<>(a.length);
        for (Object o : a) l.add((T) o);
        return new StreamImpl<T>(l);
    }
    static <T> Stream<T> concat(Stream<? extends T> a, Stream<? extends T> b) {
        ArrayList<T> l = new ArrayList<>();
        a.forEach(l::add);
        b.forEach(l::add);
        return new StreamImpl<T>(l);
    }
    private <R> StreamImpl<R> next(ArrayList<R> l) { StreamImpl<R> s = new StreamImpl<>(l); s.closers = closers; return s; }

    public Iterator<T> iterator() { return items.iterator(); }
    public void close() { if (closers != null) for (Runnable r : closers) r.run(); closers = null; }
    public Stream<T> onClose(Runnable r) { if (closers == null) closers = new ArrayList<>(); closers.add(r); return this; }
    public Stream<T> sequential() { return this; }
    public Stream<T> parallel() { return this; }
    public Stream<T> unordered() { return this; }

    public Stream<T> filter(Predicate<? super T> p) {
        ArrayList<T> l = new ArrayList<>();
        for (T t : items) if (p.test(t)) l.add(t);
        return next(l);
    }
    public <R> Stream<R> map(Function<? super T, ? extends R> f) {
        ArrayList<R> l = new ArrayList<>(items.size());
        for (T t : items) l.add(f.apply(t));
        return next(l);
    }
    public <R> Stream<R> flatMap(Function<? super T, ? extends Stream<? extends R>> f) {
        ArrayList<R> l = new ArrayList<>();
        for (T t : items) { Stream<? extends R> s = f.apply(t); if (s != null) s.forEach(l::add); }
        return next(l);
    }
    public IntStream mapToInt(ToIntFunction<? super T> f) {
        int[] a = new int[items.size()];
        for (int i = 0; i < a.length; i++) a[i] = f.applyAsInt(items.get(i));
        return new IntStreamImpl(a);
    }
    public LongStream mapToLong(ToLongFunction<? super T> f) {
        long[] a = new long[items.size()];
        for (int i = 0; i < a.length; i++) a[i] = f.applyAsLong(items.get(i));
        return new LongStreamImpl(a);
    }
    public DoubleStream mapToDouble(ToDoubleFunction<? super T> f) {
        double[] a = new double[items.size()];
        for (int i = 0; i < a.length; i++) a[i] = f.applyAsDouble(items.get(i));
        return new DoubleStreamImpl(a);
    }
    public Stream<T> distinct() { return next(new ArrayList<T>(new LinkedHashSet<T>(items))); }
    @SuppressWarnings("unchecked")
    public Stream<T> sorted() { return sorted((Comparator<? super T>) (Comparator<Object>) (a, b) -> ((Comparable<Object>) a).compareTo(b)); }
    public Stream<T> sorted(Comparator<? super T> c) {
        ArrayList<T> l = new ArrayList<>(items);
        l.sort(c);
        return next(l);
    }
    public Stream<T> peek(Consumer<? super T> c) { for (T t : items) c.accept(t); return this; }
    public Stream<T> limit(long n) {
        if (n < 0) throw new IllegalArgumentException(Long.toString(n));
        return next(new ArrayList<T>(items.subList(0, (int) Math.min(n, items.size()))));
    }
    public Stream<T> skip(long n) {
        if (n < 0) throw new IllegalArgumentException(Long.toString(n));
        return next(new ArrayList<T>(items.subList((int) Math.min(n, items.size()), items.size())));
    }
    public Stream<T> takeWhile(Predicate<? super T> p) {
        ArrayList<T> l = new ArrayList<>();
        for (T t : items) { if (!p.test(t)) break; l.add(t); }
        return next(l);
    }
    public Stream<T> dropWhile(Predicate<? super T> p) {
        int i = 0;
        while (i < items.size() && p.test(items.get(i))) i++;
        return next(new ArrayList<T>(items.subList(i, items.size())));
    }
    public void forEach(Consumer<? super T> c) { for (T t : items) c.accept(t); }
    public void forEachOrdered(Consumer<? super T> c) { forEach(c); }
    public Object[] toArray() { return items.toArray(); }
    public <A> A[] toArray(IntFunction<A[]> gen) { return items.toArray(gen.apply(items.size())); }
    public T reduce(T identity, BinaryOperator<T> op) {
        T r = identity;
        for (T t : items) r = op.apply(r, t);
        return r;
    }
    public Optional<T> reduce(BinaryOperator<T> op) {
        if (items.isEmpty()) return Optional.empty();
        T r = items.get(0);
        for (int i = 1; i < items.size(); i++) r = op.apply(r, items.get(i));
        return Optional.of(r);
    }
    public <U> U reduce(U identity, BiFunction<U, ? super T, U> acc, BinaryOperator<U> comb) {
        U r = identity;
        for (T t : items) r = acc.apply(r, t);
        return r;
    }
    public <R> R collect(Supplier<R> s, BiConsumer<R, ? super T> acc, BiConsumer<R, R> comb) {
        R r = s.get();
        for (T t : items) acc.accept(r, t);
        return r;
    }
    public <R, A> R collect(Collector<? super T, A, R> c) {
        A a = c.supplier().get();
        BiConsumer<A, ? super T> acc = c.accumulator();
        for (T t : items) acc.accept(a, t);
        return c.finisher().apply(a);
    }
    public List<T> toList() { return Collections.unmodifiableList(new ArrayList<T>(items)); }
    public Optional<T> min(Comparator<? super T> c) {
        T m = null; boolean any = false;
        for (T t : items) if (!any || c.compare(t, m) < 0) { m = t; any = true; }
        return any ? Optional.of(m) : Optional.empty();
    }
    public Optional<T> max(Comparator<? super T> c) {
        T m = null; boolean any = false;
        for (T t : items) if (!any || c.compare(t, m) > 0) { m = t; any = true; }
        return any ? Optional.of(m) : Optional.empty();
    }
    public long count() { return items.size(); }
    public boolean anyMatch(Predicate<? super T> p) { for (T t : items) if (p.test(t)) return true; return false; }
    public boolean allMatch(Predicate<? super T> p) { for (T t : items) if (!p.test(t)) return false; return true; }
    public boolean noneMatch(Predicate<? super T> p) { return !anyMatch(p); }
    public Optional<T> findFirst() { return items.isEmpty() ? Optional.empty() : Optional.of(items.get(0)); }
    public Optional<T> findAny() { return findFirst(); }
}
