// Pattern switch (SwitchBootstraps.typeSwitch / enumSwitch) over sealed
// hierarchies, with guards, null, records and enums; and the classic
// switches on strings and enums javac lowers without invokedynamic.
public class Switches {
    sealed interface Shape permits Circle, Rect, Tri {}
    record Circle(double r) implements Shape {}
    record Rect(int w, int h) implements Shape {}
    static final class Tri implements Shape {
        final int base, height;
        Tri(int base, int height) { this.base = base; this.height = height; }
    }

    enum Color { RED, GREEN, BLUE }

    static String area(Shape s) {
        return switch (s) {
            case Circle c when c.r() > 10 -> "big circle";
            case Circle c -> "circle " + (int) (Math.PI * c.r() * c.r());
            case Rect(int w, int h) when w == h -> "square " + w * h;
            case Rect r -> "rect " + r.w() * r.h();
            case Tri t -> "tri " + (t.base * t.height / 2);
        };
    }

    static String kind(Object o) {
        return switch (o) {
            case null -> "null!";
            case Integer i when i > 100 -> "large int " + i;
            case Integer i -> "int " + i;
            case String s -> "string of " + s.length();
            case Color c -> "color #" + c.ordinal() + " " + c.name();
            case int[] a -> "int array of " + a.length;
            default -> "other " + o.getClass().getSimpleName();
        };
    }

    // an enum selector with patterns: enumSwitch, labels by constant name
    static String shade(Color c) {
        return switch (c) {
            case RED -> "warm";
            case Color x when x.ordinal() > 1 -> "cool " + x;
            case Color x -> "neutral " + x;
        };
    }

    static int classicString(String s) {
        switch (s) {
            case "one": return 1;
            case "two": return 2;
            case "Aa": return 10;     // "Aa" and "BB" share a hashCode
            case "BB": return 11;
            default: return -1;
        }
    }

    static String classicEnum(Color c) {
        switch (c) {
            case RED: return "r";
            case GREEN: return "g";
            default: return "?";
        }
    }

    public static void main(String[] args) {
        Shape[] shapes = { new Circle(1), new Circle(20), new Rect(3, 3), new Rect(2, 5), new Tri(4, 6) };
        for (Shape s : shapes) System.out.println(area(s));

        Object[] things = { null, 5, 500, "hello", Color.BLUE, new int[7], 2.5, new Rect(1, 1) };
        for (Object o : things) System.out.println(kind(o));

        for (Color c : Color.values()) System.out.println("shade " + shade(c));

        String[] strs = { "one", "two", "Aa", "BB", "three" };
        for (String s : strs) System.out.println(s + " -> " + classicString(s));
        for (Color c : Color.values()) System.out.println(c + " -> " + classicEnum(c) + " " + c.compareTo(Color.GREEN));

        int sum = 0;
        for (int i = 0; i < 20; i++) {
            switch (i % 5) {
                case 0 -> sum += 1;
                case 1, 2 -> sum += 10;
                case 3 -> { sum += 100; }
                default -> sum += 1000;
            }
        }
        System.out.println("arrow switch sum " + sum);
    }
}
