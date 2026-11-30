/* jvmrecomp classlib -- our own java.util.stream.LongStream (MIT). */
package java.util.stream;

import java.util.function.*;

public interface LongStream extends BaseStream<Long, LongStream> {
    static LongStream of(long... values) { return new LongStreamImpl(values); }
    static LongStream empty() { return new LongStreamImpl(new long[0]); }
    static LongStream range(long a, long b) {
        long[] r = new long[(int) Math.max(0, b - a)];
        for (int i = 0; i < r.length; i++) r[i] = (long) (a + i);
        return new LongStreamImpl(r);
    }
    static LongStream rangeClosed(long a, long b) { return range(a, (long) (b + 1)); }
    LongStream map(LongUnaryOperator f);
    LongStream filter(LongPredicate p);
    <U> Stream<U> mapToObj(LongFunction<? extends U> f);
    Stream<Long> boxed();
    LongStream distinct();
    LongStream sorted();
    LongStream limit(long n);
    LongStream skip(long n);
    void forEach(LongConsumer c);
    long[] toArray();
    long sum();
    long count();
    java.util.OptionalDouble average();
    long reduce(long identity, LongBinaryOperator op);
    boolean anyMatch(LongPredicate p);
    boolean allMatch(LongPredicate p);
    boolean noneMatch(LongPredicate p);
}
