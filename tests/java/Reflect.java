/* Reflect: Class.forName on the closed world, declared methods, fields and
 * constructors, Method.invoke, Constructor.newInstance, Field get/set,
 * enum constants, Array.newInstance. Member order is unspecified in Java,
 * so lists are sorted before printing. */
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

public class Reflect {
    static class Base {
        public int baseValue() { return 7; }
        public String who() { return "base"; }
    }

    static class Shape extends Base {
        static int created;
        static { System.out.println("Shape <clinit>"); }
        int sides;
        String name;
        private double area = 1.5;
        public Shape() { this(4, "square"); }
        public Shape(int sides, String name) { this.sides = sides; this.name = name; created++; }
        public int getSides() { return sides; }
        public String describe(String prefix, int times) {
            String s = "";
            for (int i = 0; i < times; i++) s += prefix;
            return s + name + "/" + sides;
        }
        public static long twice(long v) { return v * 2; }
        public boolean big(double limit) { return area > limit; }
        public void fail() { throw new IllegalStateException("from fail"); }
        public String who() { return "shape"; }
    }

    enum Color { RED, GREEN, BLUE }

    static String sorted(String[] a) {
        for (int i = 1; i < a.length; i++)
            for (int j = i; j > 0 && a[j - 1].compareTo(a[j]) > 0; j--) { String t = a[j]; a[j] = a[j - 1]; a[j - 1] = t; }
        String s = "";
        for (String x : a) s += (s.isEmpty() ? "" : " ") + x;
        return s;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("before forName");
        Class<?> c = Class.forName("Reflect$Shape");
        System.out.println("forName: " + c.getName() + " super " + c.getSuperclass().getName());

        Method[] ms = c.getDeclaredMethods();
        String[] names = new String[ms.length];
        for (int i = 0; i < ms.length; i++) names[i] = ms[i].getName() + "/" + ms[i].getParameterCount();
        System.out.println("declared methods: " + sorted(names));

        Constructor<?>[] cs = c.getDeclaredConstructors();
        System.out.println("constructors: " + cs.length);
        Constructor<?> k = c.getDeclaredConstructor(int.class, String.class);
        Object tri = k.newInstance(3, "tri");
        Object sq = c.newInstance();
        System.out.println("created " + Shape.created);

        Method describe = c.getMethod("describe", String.class, int.class);
        System.out.println("invoke: " + describe.invoke(tri, "<", 2) + " " + describe.invoke(sq, ">", 1));
        System.out.println("return type " + describe.getReturnType().getName() + ", params "
                + describe.getParameterTypes()[0].getName() + " " + describe.getParameterTypes()[1].getName());
        Method sides = c.getDeclaredMethod("getSides");
        Object boxed = sides.invoke(tri);
        System.out.println("boxed int: " + boxed + " " + (boxed instanceof Integer));
        Method twice = c.getDeclaredMethod("twice", long.class);
        System.out.println("static: " + twice.invoke(null, 21L) + " static flag " + ((twice.getModifiers() & 8) != 0));
        System.out.println("boolean: " + c.getDeclaredMethod("big", double.class).invoke(tri, 1.0));
        // inherited public method, and virtual dispatch through a Method
        System.out.println("inherited: " + c.getMethod("baseValue").invoke(tri));
        System.out.println("virtual: " + Base.class.getMethod("who").invoke(tri));
        try {
            c.getDeclaredMethod("fail").invoke(tri);
        } catch (InvocationTargetException e) {
            System.out.println("wrapped: " + e.getCause().getMessage());
        }
        try {
            c.getDeclaredMethod("nope");
        } catch (NoSuchMethodException e) {
            System.out.println("NoSuchMethodException");
        }

        Field[] fs = c.getDeclaredFields();
        String[] fnames = new String[fs.length];
        for (int i = 0; i < fs.length; i++) fnames[i] = fs[i].getName() + ":" + fs[i].getType().getName();
        System.out.println("fields: " + sorted(fnames));
        Field f = c.getDeclaredField("sides");
        f.setInt(tri, 5);
        Field nm = c.getDeclaredField("name");
        nm.set(tri, "penta");
        System.out.println("after set: " + describe.invoke(tri, "", 0) + " get " + f.get(tri));
        Field area = c.getDeclaredField("area");
        area.setAccessible(true);
        System.out.println("private double: " + area.getDouble(tri));
        Field created = c.getDeclaredField("created");
        created.setInt(null, 100);
        System.out.println("static field: " + Shape.created);

        try {
            Class.forName("no.such.Klass");
        } catch (ClassNotFoundException e) {
            System.out.println("ClassNotFoundException " + e.getMessage());
        }

        Object[] colors = Color.class.getEnumConstants();
        System.out.println("enum: " + colors.length + " " + colors[2] + " isEnum " + Color.class.isEnum());

        Object ia = Array.newInstance(int.class, 3);
        Object sa = Array.newInstance(String.class, 2);
        System.out.println("arrays: " + ((int[]) ia).length + " " + ((String[]) sa).length + " " + Array.getLength(sa));
    }
}
