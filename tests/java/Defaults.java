// Interfaces: default methods (inherited, overridden, calling abstract
// methods), the most specific default winning, I.super.m(), static and
// private interface methods, interface constants, diamond inheritance,
// abstract classes in between, and dispatch through itables.
public class Defaults {
    interface Animal {
        String name();
        default String speak() { return name() + " makes a sound"; }
        default String intro() { return "I am " + name() + ". " + speak(); }
        static Animal of(String n) { return () -> n; }
    }
    interface Loud extends Animal {
        int VOLUME = 11;
        @Override default String speak() { return name() + " SHOUTS at " + VOLUME + " " + helper(); }
        private String helper() { return "(loudly)"; }
    }
    interface Pet {
        default String speak() { return "pet noise"; }
        default int legs() { return 4; }
    }
    static class Dog implements Animal {
        public String name() { return "dog"; }
        @Override public String speak() { return "woof"; }
    }
    static class Cat implements Animal {
        public String name() { return "cat"; }
    }
    static class Lion implements Loud {
        public String name() { return "lion"; }
    }
    static class Parrot implements Loud, Pet {
        public String name() { return "parrot"; }
        // both Loud and Pet have speak(): must choose
        @Override public String speak() { return Pet.super.speak() + " / " + Loud.super.speak(); }
        @Override public int legs() { return 2; }
    }
    static abstract class Base implements Animal {
        public String name() { return "base:" + kind(); }
        abstract String kind();
    }
    static class Derived extends Base {
        String kind() { return "derived"; }
    }
    static class MoreDerived extends Derived implements Loud {
        @Override String kind() { return "more"; }
    }

    interface Counter { int next(); default int skip(int n) { int v = 0; for (int i = 0; i < n; i++) v = next(); return v; } }
    static class Seq implements Counter { int i; public int next() { return ++i; } }

    // generic interface with a default over a bridge
    interface Transformer<T> { T apply(T t); default T twice(T t) { return apply(apply(t)); } }
    static class Upper implements Transformer<String> { public String apply(String s) { return s.toUpperCase() + "!"; } }

    // I.super.m() where I inherits the default m from its superinterface
    interface Quiet extends Loud { }
    static class Mouse implements Quiet {
        public String name() { return "mouse"; }
        @Override public String speak() { return "squeak, " + Quiet.super.speak(); }
    }

    public static void main(String[] args) {
        Animal[] zoo = { new Dog(), new Cat(), new Lion(), new Parrot(), new Derived(), new MoreDerived(), Animal.of("ghost") };
        for (Animal a : zoo) System.out.println(a.intro());
        Pet p = new Parrot();
        System.out.println("parrot legs " + p.legs() + " volume " + Loud.VOLUME);
        Seq s = new Seq();
        System.out.println("skip " + s.skip(5) + " then " + s.next());
        Counter c = s;
        System.out.println("via interface " + c.skip(2));
        Transformer<String> t = new Upper();
        System.out.println(t.twice("abc"));
        Object o = new Lion();
        System.out.println("lion is Animal " + (o instanceof Animal) + " Loud " + (o instanceof Loud) + " Pet " + (o instanceof Pet));
        // the same call site over many receiver classes (itable cache)
        int total = 0;
        for (int round = 0; round < 100; round++)
            for (Animal a : zoo) total += a.speak().length();
        System.out.println("total " + total);
        System.out.println(new Mouse().speak());
    }
}
