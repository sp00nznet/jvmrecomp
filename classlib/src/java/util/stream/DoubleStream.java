/* jvmrecomp classlib -- our own java.util.stream.DoubleStream (MIT). */
package java.util.stream;

import java.util.function.*;

public interface DoubleStream extends BaseStream<Double, DoubleStream> {
    static DoubleStream of(double... values) { return new DoubleStreamImpl(values); }
    static DoubleStream empty() { return new DoubleStreamImpl(new double[0]); }
    DoubleStream map(DoubleUnaryOperator f);
    DoubleStream filter(DoublePredicate p);
    <U> Stream<U> mapToObj(DoubleFunction<? extends U> f);
    Stream<Double> boxed();
    DoubleStream distinct();
    DoubleStream sorted();
    DoubleStream limit(long n);
    DoubleStream skip(long n);
    void forEach(DoubleConsumer c);
    double[] toArray();
    double sum();
    long count();
    java.util.OptionalDouble average();
    double reduce(double identity, DoubleBinaryOperator op);
    boolean anyMatch(DoublePredicate p);
    boolean allMatch(DoublePredicate p);
    boolean noneMatch(DoublePredicate p);
}
