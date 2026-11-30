/* jvmrecomp classlib -- our own java.util.stream.IntStream (MIT). */
package java.util.stream;

import java.util.function.*;

public interface IntStream extends BaseStream<Integer, IntStream> {
    static IntStream of(int... values) { return new IntStreamImpl(values); }
    static IntStream empty() { return new IntStreamImpl(new int[0]); }
    static IntStream range(int a, int b) {
        int[] r = new int[(int) Math.max(0, b - a)];
        for (int i = 0; i < r.length; i++) r[i] = (int) (a + i);
        return new IntStreamImpl(r);
    }
    static IntStream rangeClosed(int a, int b) { return range(a, (int) (b + 1)); }
    IntStream map(IntUnaryOperator f);
    IntStream filter(IntPredicate p);
    <U> Stream<U> mapToObj(IntFunction<? extends U> f);
    Stream<Integer> boxed();
    IntStream distinct();
    IntStream sorted();
    IntStream limit(long n);
    IntStream skip(long n);
    void forEach(IntConsumer c);
    int[] toArray();
    int sum();
    long count();
    java.util.OptionalDouble average();
    int reduce(int identity, IntBinaryOperator op);
    boolean anyMatch(IntPredicate p);
    boolean allMatch(IntPredicate p);
    boolean noneMatch(IntPredicate p);
}
