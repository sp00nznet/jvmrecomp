/* jvmrecomp classlib -- our own java.util.Arrays (MIT). Sorts of objects are
 * stable merge sorts (the order Java's stable sort gives); sorts of numbers
 * order -0.0 before 0.0 and NaN last, as Java does. */
package java.util;

public final class Arrays {
    private Arrays() {}

    public static void fill(Object[] a, Object v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(int[] a, int v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(long[] a, long v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(double[] a, double v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(float[] a, float v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(boolean[] a, boolean v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(byte[] a, byte v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(char[] a, char v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(short[] a, short v) { for (int i = 0; i < a.length; i++) a[i] = v; }
    public static void fill(Object[] a, int from, int to, Object v) { for (int i = from; i < to; i++) a[i] = v; }
    public static void fill(int[] a, int from, int to, int v) { for (int i = from; i < to; i++) a[i] = v; }

    public static <T> T[] copyOf(T[] a, int n) {
        Object[] b = new Object[n];      // ponytail: element type not kept (arrays are untyped here)
        System.arraycopy(a, 0, b, 0, Math.min(n, a.length));
        return (T[]) b;
    }
    public static int[] copyOf(int[] a, int n) { int[] b = new int[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }
    public static double[] copyOf(double[] a, int n) { double[] b = new double[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }
    public static byte[] copyOf(byte[] a, int n) { byte[] b = new byte[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }
    public static char[] copyOf(char[] a, int n) { char[] b = new char[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }

    public static <T> List<T> asList(T... a) {
        ArrayList<T> l = new ArrayList<>(a.length);
        for (T t : a) l.add(t);
        return l;   // ponytail: a copy, not a view of the array
    }

    public static void sort(Object[] a) { sort(a, 0, a.length, null); }
    public static <T> void sort(T[] a, Comparator<? super T> c) { sort(a, 0, a.length, c); }
    public static <T> void sort(T[] a, int from, int to, Comparator<? super T> c) {
        Object[] tmp = new Object[to - from];
        mergeSort(a, tmp, from, to, (Comparator<Object>) c);
    }

    private static int cmp(Object x, Object y, Comparator<Object> c) {
        return c != null ? c.compare(x, y) : ((Comparable<Object>) x).compareTo(y);
    }

    private static void mergeSort(Object[] a, Object[] tmp, int lo, int hi, Comparator<Object> c) {
        if (hi - lo < 2) return;
        if (hi - lo <= 16) {                  // insertion sort, stable
            for (int i = lo + 1; i < hi; i++) {
                Object x = a[i];
                int j = i - 1;
                while (j >= lo && cmp(a[j], x, c) > 0) { a[j + 1] = a[j]; j--; }
                a[j + 1] = x;
            }
            return;
        }
        int mid = (lo + hi) >>> 1;
        mergeSort(a, tmp, lo, mid, c);
        mergeSort(a, tmp, mid, hi, c);
        if (cmp(a[mid - 1], a[mid], c) <= 0) return;
        System.arraycopy(a, lo, tmp, 0, mid - lo);
        int i = 0, j = mid, k = lo, n = mid - lo;
        while (i < n && j < hi) a[k++] = cmp(a[j], tmp[i], c) < 0 ? a[j++] : tmp[i++];
        while (i < n) a[k++] = tmp[i++];
    }

    public static void sort(int[] a) {
        for (int i = 1; i < a.length; i++) { int x = a[i], j = i - 1; while (j >= 0 && a[j] > x) { a[j + 1] = a[j]; j--; } a[j + 1] = x; }
    }
    public static void sort(double[] a) {
        for (int i = 1; i < a.length; i++) {
            double x = a[i]; int j = i - 1;
            while (j >= 0 && Double.compare(a[j], x) > 0) { a[j + 1] = a[j]; j--; }
            a[j + 1] = x;
        }
    }

    public static int binarySearch(int[] a, int key) {
        int lo = 0, hi = a.length - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (a[mid] < key) lo = mid + 1; else if (a[mid] > key) hi = mid - 1; else return mid;
        }
        return -(lo + 1);
    }

    public static boolean equals(int[] a, int[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }

    public static String toString(Object[] a) {
        if (a == null) return "null";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(", "); sb.append(String.valueOf(a[i])); }
        return sb.append(']').toString();
    }
    public static boolean equals(Object[] a, Object[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (!Objects.equals(a[i], b[i])) return false;
        return true;
    }
    public static boolean equals(long[] a, long[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }
    public static <T> java.util.stream.Stream<T> stream(T[] a) { return java.util.stream.Stream.of(a.clone()); }
    public static java.util.stream.LongStream stream(long[] a) { return java.util.stream.LongStream.of(a.clone()); }
    public static java.util.stream.IntStream stream(int[] a) { return java.util.stream.IntStream.of(a.clone()); }
    public static long[] copyOf(long[] a, int n) { long[] b = new long[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }
    public static float[] copyOf(float[] a, int n) { float[] b = new float[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }
    public static short[] copyOf(short[] a, int n) { short[] b = new short[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }
    public static boolean[] copyOf(boolean[] a, int n) { boolean[] b = new boolean[n]; System.arraycopy(a, 0, b, 0, Math.min(n, a.length)); return b; }
    public static byte[] copyOfRange(byte[] a, int from, int to) {
        if (from > to) throw new IllegalArgumentException(from + " > " + to);
        byte[] b = new byte[to - from];
        System.arraycopy(a, from, b, 0, Math.min(a.length - from, to - from));
        return b;
    }
    public static void fill(byte[] a, int from, int to, byte v) { for (int i = from; i < to; i++) a[i] = v; }
    public static void fill(long[] a, int from, int to, long v) { for (int i = from; i < to; i++) a[i] = v; }
    public static int hashCode(int[] a) {
        if (a == null) return 0;
        int h = 1;
        for (int v : a) h = 31 * h + v;
        return h;
    }
    public static int hashCode(Object[] a) {
        if (a == null) return 0;
        int h = 1;
        for (Object v : a) h = 31 * h + (v == null ? 0 : v.hashCode());
        return h;
    }
    public static boolean equals(byte[] a, byte[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }
    public static boolean equals(char[] a, char[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }
    public static boolean equals(short[] a, short[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }
    public static boolean equals(float[] a, float[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (Float.floatToIntBits(a[i]) != Float.floatToIntBits(b[i])) return false;
        return true;
    }
    public static boolean equals(double[] a, double[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (Double.doubleToLongBits(a[i]) != Double.doubleToLongBits(b[i])) return false;
        return true;
    }
    public static boolean equals(boolean[] a, boolean[] b) {
        if (a == b) return true;
        if (a == null || b == null || a.length != b.length) return false;
        for (int i = 0; i < a.length; i++) if (a[i] != b[i]) return false;
        return true;
    }
}
