// String concatenation through invokedynamic (StringConcatFactory): every
// argument type, constants folded into the recipe, null, objects with their
// own toString, and Java's float/double formatting.
public class Concat {
    static class Point {
        final int x, y;
        Point(int x, int y) { this.x = x; this.y = y; }
        @Override public String toString() { return "(" + x + "," + y + ")"; }
    }

    static final String CONST = "K";

    public static void main(String[] args) {
        int i = -42;
        long l = 1234567890123L;
        char c = 'Z';
        boolean t = true, f = false;
        byte b = (byte) 200;
        short s = (short) 40000;
        String str = "str";
        String nul = null;
        Object obj = new Point(3, 4);
        Object onull = null;
        System.out.println("i=" + i + " l=" + l + " c=" + c + " t=" + t + " f=" + f);
        System.out.println("b=" + b + " s=" + s + " str=" + str + " nul=" + nul);
        System.out.println("obj=" + obj + " onull=" + onull + " " + CONST + CONST);
        System.out.println(i + l + "|" + (i + l));
        System.out.println("" + c + c + 'x');
        System.out.println("unicode: é中☃ " + "😀");
        System.out.println("tab\tquote\"backslash\\ question?? end");

        float[] fs = {1.5f, 0.1f, 100.0f, 1e10f, 1.0e-5f, -3.25f, 0f, -0f,
                      Float.MAX_VALUE, Float.MIN_VALUE, 1f / 3f, 16777216f};
        for (float v : fs) System.out.println("float " + v);
        double[] ds = {1.5, 0.1, 100.0, 1e10, 1.0e-5, -3.25, 0.0, -0.0, 1e7, 9999999.0,
                       0.001, 0.0001, Double.MAX_VALUE, Double.MIN_VALUE, 1.0 / 3.0, 2.0 / 3.0,
                       123456789.125, 1e21, 1e-300, Math.PI};
        for (double v : ds) System.out.println("double " + v);
        System.out.println("nan " + (0.0 / 0.0) + " inf " + (1.0 / 0.0) + " -inf " + (-1.0f / 0.0f));

        // a long chain, as javac splits recipes past 200 slots
        String acc = "";
        for (int k = 0; k < 5; k++) acc = acc + k + ",";
        System.out.println(acc);

        StringBuilder sb = new StringBuilder();
        sb.append("sb:").append(7).append(' ').append(2.5).append(true);
        System.out.println(sb.toString());
        System.out.println(String.valueOf(3.0f) + String.valueOf(12L) + String.valueOf('q'));
    }
}
