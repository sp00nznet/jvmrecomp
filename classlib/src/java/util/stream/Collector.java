/* jvmrecomp classlib -- our own java.util.stream.Collector (MIT).
 * ponytail: no characteristics (our streams are sequential and eager). */
package java.util.stream;

import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;

public interface Collector<T, A, R> {
    Supplier<A> supplier();
    BiConsumer<A, T> accumulator();
    BinaryOperator<A> combiner();
    Function<A, R> finisher();

    static <T, A, R> Collector<T, A, R> of(Supplier<A> s, BiConsumer<A, T> acc, BinaryOperator<A> comb, Function<A, R> fin) {
        return new Collector<T, A, R>() {
            public Supplier<A> supplier() { return s; }
            public BiConsumer<A, T> accumulator() { return acc; }
            public BinaryOperator<A> combiner() { return comb; }
            public Function<A, R> finisher() { return fin; }
        };
    }
}
