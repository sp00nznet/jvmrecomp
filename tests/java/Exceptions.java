// Exceptions: try/catch/finally, rethrow, nesting, propagation through frames,
// runtime-raised exceptions (/ by zero, array bounds, casts, null receiver),
// custom exception classes, and locals that must survive into a handler.
public class Exceptions {
    static class Boom extends RuntimeException {
        final int code;
        Boom(String msg, int code) { super(msg); this.code = code; }
    }

    static class Checked extends Exception {
        Checked(String msg, Throwable cause) { super(msg, cause); }
    }

    static int depth(int n) {
        if (n == 0) throw new Boom("bottom", 42);
        return depth(n - 1) + 1;
    }

    static int finallyReturn() {
        int x = 1;
        try {
            x = 2;
            throw new IllegalStateException("in try");
        } catch (IllegalStateException e) {
            x = 3;
            return x;
        } finally {
            System.out.println("finally sees x=" + x);
        }
    }

    static String classify(Object o) {
        try {
            String s = (String) o;
            return "string of " + s.length();
        } catch (ClassCastException e) {
            return "not a string";
        } catch (NullPointerException e) {
            return "null";
        }
    }

    static void wrap() throws Checked {
        try {
            int[] a = new int[2];
            a[5] = 1;
        } catch (ArrayIndexOutOfBoundsException e) {
            throw new Checked("wrapped", e);
        }
    }

    public static void main(String[] args) {
        // propagation through frames, a custom field on the exception
        try {
            depth(5);
        } catch (Boom b) {
            System.out.println("caught " + b.getMessage() + " code=" + b.code);
        }

        // locals assigned in the try are visible in the handler
        int counter = 0;
        long big = 1L << 40;
        try {
            for (int i = 0; i < 10; i++) {
                counter += i;
                big += i;
                if (i == 6) throw new Boom("six", i);
            }
        } catch (Boom b) {
            System.out.println("counter=" + counter + " big=" + big + " at " + b.code);
        }

        // arithmetic and arrays raise from the runtime
        int zero = args.length;
        try {
            System.out.println(10 / zero);
        } catch (ArithmeticException e) {
            System.out.println("arith: " + e.getMessage());
        }
        try {
            long lz = zero;
            System.out.println(10L % lz);
        } catch (ArithmeticException e) {
            System.out.println("arith long: " + e.getMessage());
        }
        try {
            int[] a = new int[3];
            a[3] = 1;
        } catch (ArrayIndexOutOfBoundsException e) {
            System.out.println("aioobe: " + e.getMessage());
        }
        try {
            int[] neg = new int[zero - 1];
            System.out.println(neg.length);
        } catch (NegativeArraySizeException e) {
            System.out.println("negative: " + e.getMessage());
        }

        System.out.println(classify("hello"));
        System.out.println(classify(Integer.valueOf(3)));
        System.out.println(classify(null));

        // finally runs on the way out of a return in a handler
        System.out.println("finallyReturn=" + finallyReturn());

        // nested handlers, rethrow, the cause chain
        try {
            try {
                wrap();
            } catch (Checked c) {
                System.out.println("inner: " + c.getMessage() + " cause=" + c.getCause().getClass().getName());
                throw new RuntimeException("outer", c);
            } finally {
                System.out.println("inner finally");
            }
        } catch (RuntimeException r) {
            System.out.println("outer: " + r.getMessage() + " <- " + r.getCause().getMessage());
        }

        // catch by superclass, toString of exceptions
        try {
            throw new Boom("as Exception", 7);
        } catch (Exception e) {
            System.out.println("super catch: " + e);
        }
        Throwable t = new IllegalArgumentException();
        System.out.println("no message: " + t);

        // multi-catch
        for (int k = 0; k < 3; k++) {
            try {
                if (k == 0) throw new IllegalArgumentException("iae");
                if (k == 1) throw new UnsupportedOperationException("uoe");
                System.out.println("k=" + k + " no throw");
            } catch (IllegalArgumentException | UnsupportedOperationException e) {
                System.out.println("multi " + k + ": " + e.getMessage());
            }
        }

        // an exception thrown and caught in a loop many times
        int caught = 0;
        for (int i = 0; i < 1000; i++) {
            try {
                if (i % 3 == 0) throw new Boom("x", i);
            } catch (Boom b) {
                caught++;
            }
        }
        System.out.println("caught in loop: " + caught);

        // a String method raising
        try {
            "abc".charAt(10);
        } catch (StringIndexOutOfBoundsException e) {
            System.out.println("sioobe caught");
        }

        // NumberFormatException from the class library
        try {
            Integer.parseInt("12x");
        } catch (NumberFormatException e) {
            System.out.println("nfe: " + e.getMessage());
        }
        // implicit NullPointerException on field and array access
        Holder h = null;
        try { System.out.println(h.value); } catch (NullPointerException e) { System.out.println("npe: field read"); }
        try { h.value = 3; } catch (NullPointerException e) { System.out.println("npe: field write"); }
        int[] arr = null;
        try { arr[0] = 1; } catch (NullPointerException e) { System.out.println("npe: array store"); }
        try { System.out.println(arr.length); } catch (NullPointerException e) { System.out.println("npe: array length"); }
        System.out.println("done");
    }
    static final class Holder { int value; }
}
