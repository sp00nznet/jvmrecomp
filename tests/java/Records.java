// Records: the toString / hashCode / equals that ObjectMethods bootstraps,
// over every component type, nested records, compact constructors, explicit
// accessors, records implementing interfaces, and record patterns.
public class Records {
    record Point(int x, int y) {}
    record Empty() {}
    record Mixed(boolean z, byte b, char c, short s, int i, long l, float f, double d,
                 String str, Object obj) {}
    record Line(Point from, Point to) {
        double length() {
            int dx = to.x() - from.x(), dy = to.y() - from.y();
            return Math.sqrt(dx * dx + dy * dy);
        }
    }
    record Range(int lo, int hi) {
        Range {
            if (lo > hi) throw new IllegalArgumentException("lo > hi: " + lo + " > " + hi);
        }
        int size() { return hi - lo; }
    }
    interface Named { String name(); }
    record Person(String name, int age) implements Named {
        public String name() { return name.toUpperCase(); }
    }
    record Box<T>(T value) {}

    static String describe(Object o) {
        if (o instanceof Point(int x, int y) && x == y) return "diagonal point " + x;
        if (o instanceof Line(Point(var x1, var y1), Point to)) return "line from " + x1 + "," + y1 + " to " + to;
        if (o instanceof Box<?>(String s)) return "box of string " + s;
        return "something else: " + o;
    }

    public static void main(String[] args) {
        Point p = new Point(1, 2), q = new Point(1, 2), r = new Point(2, 1);
        System.out.println(p + " " + p.x() + " " + p.y());
        System.out.println("equals " + p.equals(q) + " " + p.equals(r) + " " + p.equals(null) + " " + p.equals("x"));
        System.out.println("hash " + p.hashCode() + " " + q.hashCode() + " " + r.hashCode());
        System.out.println(new Empty() + " " + new Empty().hashCode() + " " + new Empty().equals(new Empty()));

        Mixed m = new Mixed(true, (byte) -5, 'q', (short) 300, 77, -9_000_000_000L, 2.5f, -0.125,
                            "text", new Point(9, 9));
        Mixed m2 = new Mixed(true, (byte) -5, 'q', (short) 300, 77, -9_000_000_000L, 2.5f, -0.125,
                             "text", new Point(9, 9));
        System.out.println(m);
        System.out.println("mixed hash " + m.hashCode() + " equal " + m.equals(m2));
        Mixed nulls = new Mixed(false, (byte) 0, 'a', (short) 0, 0, 0L, 0f, 0.0, null, null);
        System.out.println(nulls + " " + nulls.hashCode());
        System.out.println("nan equality " + new Mixed(false, (byte) 0, 'a', (short) 0, 0, 0L, Float.NaN, Double.NaN, null, null)
                .equals(new Mixed(false, (byte) 0, 'a', (short) 0, 0, 0L, Float.NaN, Double.NaN, null, null)));
        System.out.println("signed zero " + new Mixed(false, (byte) 0, 'a', (short) 0, 0, 0L, 0f, 0.0, null, null)
                .equals(new Mixed(false, (byte) 0, 'a', (short) 0, 0, 0L, -0f, 0.0, null, null)));

        Line line = new Line(new Point(0, 0), new Point(3, 4));
        System.out.println(line + " length " + line.length() + " hash " + line.hashCode());

        System.out.println(new Range(2, 7) + " size " + new Range(2, 7).size());
        try {
            new Range(5, 1);
        } catch (IllegalArgumentException e) {
            System.out.println("compact ctor: " + e.getMessage());
        }

        Person person = new Person("ada", 36);
        Named n = person;
        System.out.println(person + " via interface " + n.name() + " hash " + person.hashCode());
        System.out.println(new Box<>("x") + " " + new Box<>(null) + " " + new Box<>(42).hashCode());

        System.out.println(describe(new Point(4, 4)));
        System.out.println(describe(new Point(4, 5)));
        System.out.println(describe(line));
        System.out.println(describe(new Box<>("inside")));
        System.out.println(describe(new Box<>(5)));
    }
}
