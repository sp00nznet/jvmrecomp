/* jvmrecomp classlib -- our own java.math.BigInteger (MIT): sign and
 * magnitude, the magnitude as little-endian 32-bit words. Schoolbook
 * arithmetic. ponytail: add/subtract/multiply/shift/bit ops and the
 * conversions; division only by small values (toString, BigDecimal). */
package java.math;

public class BigInteger extends Number implements Comparable<BigInteger> {
    final int signum;          /* -1, 0, 1 */
    final int[] mag;           /* little-endian words, no high zero words; empty for zero */

    public static final BigInteger ZERO = new BigInteger(0, new int[0]);
    public static final BigInteger ONE = valueOf(1);
    public static final BigInteger TWO = valueOf(2);
    public static final BigInteger TEN = valueOf(10);

    BigInteger(int signum, int[] mag) {
        int n = mag.length;
        while (n > 0 && mag[n - 1] == 0) n--;
        if (n != mag.length) { int[] t = new int[n]; System.arraycopy(mag, 0, t, 0, n); mag = t; }
        this.mag = mag;
        this.signum = n == 0 ? 0 : signum;
    }

    public static BigInteger valueOf(long v) {
        if (v == 0 && ZERO != null) return ZERO;
        long a = v < 0 ? -v : v;           /* Long.MIN_VALUE: the bits are right as unsigned */
        return new BigInteger(v < 0 ? -1 : v > 0 ? 1 : 0, new int[] { (int) a, (int) (a >>> 32) });
    }
    public BigInteger(String s) { this(s, 10); }
    public BigInteger(String s, int radix) {
        int i = 0, sign = 1;
        if (s.isEmpty()) throw new NumberFormatException("Zero length BigInteger");
        if (s.charAt(0) == '-' || s.charAt(0) == '+') { sign = s.charAt(0) == '-' ? -1 : 1; i = 1; }
        if (i >= s.length()) throw new NumberFormatException("Zero length BigInteger");
        int[] m = new int[0];
        for (; i < s.length(); i++) {
            int d = Character.digit(s.charAt(i), radix);
            if (d < 0) throw new NumberFormatException("For input string: \"" + s + "\"");
            m = mulAdd(m, radix, d);
        }
        BigInteger r = new BigInteger(sign, m);
        this.mag = r.mag;
        this.signum = r.signum;
    }
    /* signum, big-endian magnitude bytes */
    public BigInteger(int signum, byte[] magnitude) {
        int n = (magnitude.length + 3) / 4;
        int[] m = new int[n];
        for (int i = 0; i < magnitude.length; i++) {
            int b = magnitude[magnitude.length - 1 - i] & 255;
            m[i / 4] |= b << (8 * (i % 4));
        }
        BigInteger r = new BigInteger(signum, m);
        if (signum == 0 && r.signum != 0) throw new NumberFormatException("signum-magnitude mismatch");
        this.mag = r.mag;
        this.signum = r.signum;
    }

    private static int[] mulAdd(int[] m, int mul, int add) {
        int[] r = new int[m.length + 1];
        long carry = add & 0xFFFFFFFFL;
        for (int i = 0; i < m.length; i++) {
            long v = (m[i] & 0xFFFFFFFFL) * mul + carry;
            r[i] = (int) v;
            carry = v >>> 32;
        }
        r[m.length] = (int) carry;
        return r;
    }
    private static int cmpMag(int[] a, int[] b) {
        if (a.length != b.length) return a.length < b.length ? -1 : 1;
        for (int i = a.length - 1; i >= 0; i--) {
            if (a[i] != b[i]) return Integer.compareUnsigned(a[i], b[i]) < 0 ? -1 : 1;
        }
        return 0;
    }
    private static int[] addMag(int[] a, int[] b) {
        if (a.length < b.length) { int[] t = a; a = b; b = t; }
        int[] r = new int[a.length + 1];
        long carry = 0;
        for (int i = 0; i < a.length; i++) {
            long v = (a[i] & 0xFFFFFFFFL) + (i < b.length ? b[i] & 0xFFFFFFFFL : 0) + carry;
            r[i] = (int) v;
            carry = v >>> 32;
        }
        r[a.length] = (int) carry;
        return r;
    }
    private static int[] subMag(int[] a, int[] b) {      /* a >= b */
        int[] r = new int[a.length];
        long borrow = 0;
        for (int i = 0; i < a.length; i++) {
            long v = (a[i] & 0xFFFFFFFFL) - (i < b.length ? b[i] & 0xFFFFFFFFL : 0) - borrow;
            r[i] = (int) v;
            borrow = v < 0 ? 1 : 0;
        }
        return r;
    }

    public BigInteger add(BigInteger o) {
        if (o.signum == 0) return this;
        if (signum == 0) return o;
        if (signum == o.signum) return new BigInteger(signum, addMag(mag, o.mag));
        int c = cmpMag(mag, o.mag);
        if (c == 0) return ZERO;
        return c > 0 ? new BigInteger(signum, subMag(mag, o.mag)) : new BigInteger(o.signum, subMag(o.mag, mag));
    }
    public BigInteger negate() { return new BigInteger(-signum, mag); }
    public BigInteger subtract(BigInteger o) { return add(o.negate()); }
    public BigInteger abs() { return signum < 0 ? negate() : this; }
    public BigInteger multiply(BigInteger o) {
        if (signum == 0 || o.signum == 0) return ZERO;
        int[] r = new int[mag.length + o.mag.length];
        for (int i = 0; i < mag.length; i++) {
            long carry = 0;
            for (int j = 0; j < o.mag.length; j++) {
                long v = (mag[i] & 0xFFFFFFFFL) * (o.mag[j] & 0xFFFFFFFFL) + (r[i + j] & 0xFFFFFFFFL) + carry;
                r[i + j] = (int) v;
                carry = v >>> 32;
            }
            r[i + o.mag.length] = (int) carry;
        }
        return new BigInteger(signum * o.signum, r);
    }
    /* magnitude / small, remainder in rem[0] */
    static int[] divSmall(int[] m, int d, int[] rem) {
        int[] q = new int[m.length];
        long r = 0;
        for (int i = m.length - 1; i >= 0; i--) {
            long cur = (r << 32) | (m[i] & 0xFFFFFFFFL);
            q[i] = (int) (cur / d);
            r = cur % d;
        }
        rem[0] = (int) r;
        return q;
    }
    public BigInteger shiftLeft(int n) {
        if (n < 0) return shiftRight(-n);
        if (signum == 0 || n == 0) return this;
        int words = n >>> 5, bits = n & 31;
        int[] r = new int[mag.length + words + 1];
        for (int i = 0; i < mag.length; i++) {
            long v = (mag[i] & 0xFFFFFFFFL) << bits;
            r[i + words] |= (int) v;
            r[i + words + 1] |= (int) (v >>> 32);
        }
        return new BigInteger(signum, r);
    }
    /* floor division by 2^n, as the JDK's (rounds toward negative infinity) */
    public BigInteger shiftRight(int n) {
        if (n < 0) return shiftLeft(-n);
        if (signum == 0 || n == 0) return this;
        int words = n >>> 5, bits = n & 31;
        if (words >= mag.length) return signum < 0 ? valueOf(-1) : ZERO;
        int[] r = new int[mag.length - words];
        boolean lost = false;
        for (int i = 0; i < words; i++) lost |= mag[i] != 0;
        if (bits != 0 && (mag[words] & ((1 << bits) - 1)) != 0) lost = true;
        for (int i = 0; i < r.length; i++) {
            long lo = mag[i + words] & 0xFFFFFFFFL;
            long hi = i + words + 1 < mag.length ? mag[i + words + 1] & 0xFFFFFFFFL : 0;
            r[i] = (int) (((hi << 32) | lo) >>> bits);
        }
        BigInteger q = new BigInteger(signum, r);
        return signum < 0 && lost ? q.subtract(ONE) : q;
    }
    public boolean testBit(int n) {
        if (n < 0) throw new ArithmeticException("Negative bit address");
        if (signum >= 0) {
            int w = n >>> 5;
            return w < mag.length && (mag[w] >>> (n & 31) & 1) != 0;
        }
        /* two's complement of a negative: ~(|x| - 1) */
        BigInteger m1 = negate().subtract(ONE);
        return !m1.testBit(n);
    }
    public BigInteger setBit(int n) {
        if (testBit(n)) return this;
        return add(signum >= 0 ? ONE.shiftLeft(n) : ONE.shiftLeft(n));
    }
    public int bitLength() {
        if (signum == 0) return 0;
        int top = mag[mag.length - 1];
        int len = 32 * (mag.length - 1) + (32 - Integer.numberOfLeadingZeros(top));
        if (signum < 0) {       /* a power of two's negative needs one bit less */
            boolean pow2 = Integer.bitCount(top) == 1;
            for (int i = 0; i < mag.length - 1 && pow2; i++) pow2 = mag[i] == 0;
            if (pow2) len--;
        }
        return len;
    }
    public int signum() { return signum; }
    public int compareTo(BigInteger o) {
        if (signum != o.signum) return signum < o.signum ? -1 : 1;
        int c = cmpMag(mag, o.mag);
        return signum >= 0 ? c : -c;
    }
    public boolean equals(Object o) { return o instanceof BigInteger b && compareTo(b) == 0; }
    public int hashCode() {
        int h = 0;
        for (int i = mag.length - 1; i >= 0; i--) h = 31 * h + mag[i];
        return h * signum;
    }
    public long longValue() {
        long v = (mag.length > 0 ? mag[0] & 0xFFFFFFFFL : 0) | (mag.length > 1 ? (long) mag[1] << 32 : 0);
        return signum < 0 ? -v : v;
    }
    public int intValue() { return (int) longValue(); }
    public float floatValue() { return (float) doubleValue(); }
    public double doubleValue() {
        double v = 0;
        for (int i = mag.length - 1; i >= 0; i--) v = v * 4294967296.0 + (mag[i] & 0xFFFFFFFFL);
        return signum < 0 ? -v : v;
    }
    /* two's complement, big-endian, minimal length */
    public byte[] toByteArray() {
        int n = bitLength() / 8 + 1;
        byte[] out = new byte[n];
        BigInteger v = signum >= 0 ? this : negate().subtract(ONE);
        for (int i = 0; i < n; i++) {
            int w = i / 4;
            int b = w < v.mag.length ? v.mag[w] >>> (8 * (i % 4)) : 0;
            out[n - 1 - i] = (byte) (signum >= 0 ? b : ~b);
        }
        return out;
    }
    public String toString(int radix) {
        if (signum == 0) return "0";
        StringBuilder sb = new StringBuilder();
        int[] m = mag;
        int[] rem = new int[1];
        while (m.length > 0) {
            m = divSmall(m, radix, rem);
            sb.append(Character.forDigit(rem[0], radix));
            int n = m.length;
            while (n > 0 && m[n - 1] == 0) n--;
            if (n != m.length) { int[] t = new int[n]; System.arraycopy(m, 0, t, 0, n); m = t; }
        }
        if (signum < 0) sb.append('-');
        return sb.reverse().toString();
    }
    public String toString() { return toString(10); }
}
