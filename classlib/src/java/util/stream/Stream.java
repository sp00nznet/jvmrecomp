/* jvmrecomp classlib -- our own java.util.stream.Stream (MIT). */
package java.util.stream;

import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.*;

public interface Stream<T> extends BaseStream<T, Stream<T>> {
    static <T> Stream<T> of(T... values) { return StreamImpl.ofArray(values); }
    static <T> Stream<T> of(T value) { return StreamImpl.ofArray(new Object[] { value }); }
    static <T> Stream<T> empty() { return StreamImpl.ofArray(new Object[0]); }
    static <T> Stream<T> concat(Stream<? extends T> a, Stream<? extends T> b) { return StreamImpl.concat(a, b); }

    Stream<T> filter(Predicate<? super T> p);
    <R> Stream<R> map(Function<? super T, ? extends R> f);
    <R> Stream<R> flatMap(Function<? super T, ? extends Stream<? extends R>> f);
    IntStream mapToInt(ToIntFunction<? super T> f);
    LongStream mapToLong(ToLongFunction<? super T> f);
    DoubleStream mapToDouble(ToDoubleFunction<? super T> f);
    Stream<T> distinct();
    Stream<T> sorted();
    Stream<T> sorted(Comparator<? super T> c);
    Stream<T> peek(Consumer<? super T> c);
    Stream<T> limit(long n);
    Stream<T> skip(long n);
    Stream<T> takeWhile(Predicate<? super T> p);
    Stream<T> dropWhile(Predicate<? super T> p);
    void forEach(Consumer<? super T> c);
    void forEachOrdered(Consumer<? super T> c);
    Object[] toArray();
    <A> A[] toArray(IntFunction<A[]> gen);
    T reduce(T identity, BinaryOperator<T> op);
    Optional<T> reduce(BinaryOperator<T> op);
    <U> U reduce(U identity, BiFunction<U, ? super T, U> acc, BinaryOperator<U> comb);
    <R> R collect(Supplier<R> s, BiConsumer<R, ? super T> acc, BiConsumer<R, R> comb);
    <R, A> R collect(Collector<? super T, A, R> c);
    List<T> toList();
    Optional<T> min(Comparator<? super T> c);
    Optional<T> max(Comparator<? super T> c);
    long count();
    boolean anyMatch(Predicate<? super T> p);
    boolean allMatch(Predicate<? super T> p);
    boolean noneMatch(Predicate<? super T> p);
    Optional<T> findFirst();
    Optional<T> findAny();
    Stream<T> sequential();
    Stream<T> parallel();
    Stream<T> unordered();
    Stream<T> onClose(Runnable r);
}
