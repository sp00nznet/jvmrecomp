/* Jni: native methods in C (tests/java/Jni.c) through JNI: static and
 * instance natives, strings, arrays, fields, calls back into Java, a native
 * that throws, and RegisterNatives from the library's JNI_OnLoad. */
public class Jni {
    int counter = 5;
    static int staticValue = 7;

    static native int add(int a, int b);
    static native long mul(long a, long b);
    static native double half(double v);
    static native boolean isPositive(int v);
    native String greet(String who);
    native int sumArray(int[] a);
    native void fillArray(byte[] a, byte v);
    native int bumpCounter(int by);
    native int callBack(int x);
    static native void fail(String msg);
    static native int registered(int x);
    static native String className(Object o);
    static native int[] makeArray(int n);
    static native void missing();          /* no implementation anywhere */

    int twice(int x) { return 2 * x; }
    static String tag(String s, int n) { return s + "#" + n; }

    public static void main(String[] args) {
        System.loadLibrary("Jni");
        Jni j = new Jni();
        System.out.println("add " + add(40, 2) + " mul " + mul(1L << 33, 3) + " half " + half(5.0)
                + " positive " + isPositive(3) + " " + isPositive(-3));
        System.out.println(j.greet("jvmrecomp"));
        System.out.println("sum " + j.sumArray(new int[] { 1, 2, 3, 4, 5 }));
        byte[] b = new byte[4];
        j.fillArray(b, (byte) 9);
        System.out.println("filled " + b[0] + b[3]);
        System.out.println("counter " + j.bumpCounter(10) + " field " + j.counter + " static " + staticValue);
        System.out.println("callback " + j.callBack(21));
        try {
            fail("from C");
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
        }
        System.out.println("registered " + registered(6));
        System.out.println("class " + className("x") + " " + className(j));
        int[] a = makeArray(4);
        System.out.println("array " + a.length + " " + a[3]);
        try { missing(); System.out.println("missing ran?"); }
        catch (UnsatisfiedLinkError e) { System.out.println("missing: UnsatisfiedLinkError"); }
    }
}
