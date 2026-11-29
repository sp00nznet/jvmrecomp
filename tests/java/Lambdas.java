import java.io.Serializable;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.IntBinaryOperator;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

// Lambdas and method references through LambdaMetafactory: no capture,
// captured locals of every kind, captured `this`, static / bound / unbound /
// constructor / interface method references, boxing and unboxing between the
// interface's erased signature and the implementation, serializable lambdas
// (altMetafactory) and bridges.
public class Lambdas {
    interface IntOp { int apply(int a, int b); }
    interface Greeter { String greet(String name); }
    interface Shape { double area(); }
    interface Sink<T> { void accept(T t); }
    interface StringSink extends Sink<String> { void accept(String s); }
    interface SerOp extends Serializable { int run(int x); }

    record Square(double side) implements Shape {
        public double area() { return side * side; }
    }

    static class Counter {
        int n;
        String prefix;
        Counter(String prefix) { this.prefix = prefix; }
        Counter() { this("new"); }
        Runnable incrementer() { return () -> n++; }
        Greeter greeter() { return name -> prefix + ", " + name + " #" + n; }
        String describe(int k) { return prefix + k; }
    }

    static int twice(int x) { return x * 2; }

    static int apply(IntOp op, int a, int b) { return op.apply(a, b); }

    public static void main(String[] args) {
        IntOp add = (a, b) -> a + b;
        IntOp mul = (a, b) -> a * b;
        System.out.println("add " + apply(add, 3, 4) + " mul " + apply(mul, 3, 4));

        int base = 100;
        long lbase = 5_000_000_000L;
        double dbase = 0.5;
        String sbase = "cap";
        IntOp capt = (a, b) -> a + b + base;
        System.out.println("captured int " + capt.apply(1, 2));
        Supplier<String> sup = () -> sbase + ":" + base + ":" + lbase + ":" + dbase;
        System.out.println("supplier " + sup.get());

        Counter c = new Counter("hello");
        Runnable inc = c.incrementer();
        inc.run(); inc.run(); inc.run();
        System.out.println("counter " + c.n + " " + c.greeter().greet("world"));

        // boxing: Function<Integer,Integer> over int arithmetic
        Function<Integer, Integer> sq = x -> x * x;
        Function<Integer, Integer> plus1 = x -> x + 1;
        System.out.println("boxed " + sq.apply(7) + " " + plus1.apply(sq.apply(3)));
        BiFunction<Integer, Long, Long> mix = (x, y) -> x + y;
        System.out.println("bifunction " + mix.apply(2, 40L));

        // method references
        Function<Integer, Integer> st = Lambdas::twice;                 // static, unbox+box
        ToIntFunction<String> len = String::length;                    // unbound, runtime class
        Function<Integer, String> bound = c::describe;                  // bound receiver
        Supplier<Counter> ctor = Counter::new;                          // constructor
        Function<String, Counter> ctor1 = Counter::new;
        Function<Shape, Double> area = Shape::area;                     // interface method
        IntBinaryOperator max = Math::max;
        System.out.println("refs " + st.apply(21) + " " + len.applyAsInt("abcdef") + " "
                + bound.apply(9) + " " + ctor.get().prefix + " " + ctor1.apply("p").prefix
                + " " + area.apply(new Square(1.5)) + " " + max.applyAsInt(-3, 8));

        // a lambda reaching a captured array and mutating it
        int[] box = {0};
        Runnable r = () -> box[0] += 10;
        for (int k = 0; k < 4; k++) r.run();
        System.out.println("array capture " + box[0]);

        // serializable (altMetafactory with FLAG_SERIALIZABLE, plus markers)
        SerOp ser = x -> x - 1;
        Runnable marked = (Runnable & Serializable) () -> System.out.println("marked runs");
        System.out.println("serializable " + ser.run(10) + " " + (marked instanceof Serializable));
        marked.run();

        // bridges: StringSink's accept(String) and Sink's erased accept(Object)
        StringSink ss = s -> System.out.println("sink got " + s);
        ss.accept("direct");
        Sink<String> asSink = ss;
        asSink.accept("through the bridge");

        // a lambda that throws; the exception reaches the caller
        Supplier<Integer> bad = () -> { throw new IllegalStateException("from lambda"); };
        try {
            bad.get();
        } catch (IllegalStateException e) {
            System.out.println("lambda threw: " + e.getMessage());
        }

        // unboxing a null throws NullPointerException
        Function<Integer, Integer> unbox = x -> x + 1;
        try {
            unbox.apply(null);
        } catch (NullPointerException e) {
            System.out.println("unboxed null -> NPE");
        }

        // lambdas are objects implementing their interface
        Object o = add;
        System.out.println("instanceof " + (o instanceof IntOp) + " " + (o instanceof Greeter));
    }
}
