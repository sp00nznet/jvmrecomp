/* jvmrecomp classlib -- our own java.math.BigDecimal (MIT): an unscaled
 * BigInteger and a decimal scale. ponytail: construction, comparison and
 * conversion only (no arithmetic, no MathContext). */
package java.math;

public class BigDecimal extends Number implements Comparable<BigDecimal> {
    private final BigInteger unscaled;
    private final int scale;

    public static final BigDecimal ZERO = new BigDecimal(BigInteger.ZERO, 0);
    public static final BigDecimal ONE = new BigDecimal(BigInteger.ONE, 0);
    public static final BigDecimal TEN = new BigDecimal(BigInteger.TEN, 0);

    public BigDecimal(BigInteger unscaled, int scale) { this.unscaled = unscaled; this.scale = scale; }
    public BigDecimal(BigInteger v) { this(v, 0); }
    public BigDecimal(long v) { this(BigInteger.valueOf(v), 0); }
    public BigDecimal(int v) { this(BigInteger.valueOf(v), 0); }
    public BigDecimal(double v) { this(Double.toString(v)); }
    public BigDecimal(String s) {
        String t = s.trim();
        int e = Math.max(t.indexOf('e'), t.indexOf('E'));
        int exp = 0;
        if (e >= 0) { exp = Integer.parseInt(t.substring(e + 1)); t = t.substring(0, e); }
        int dot = t.indexOf('.');
        int sc = 0;
        if (dot >= 0) { sc = t.length() - dot - 1; t = t.substring(0, dot) + t.substring(dot + 1); }
        BigInteger u = new BigInteger(t);
        sc -= exp;
        while (sc < 0) { u = u.multiply(BigInteger.TEN); sc++; }
        unscaled = u;
        scale = sc;
    }
    public static BigDecimal valueOf(long v) { return new BigDecimal(v); }
    public static BigDecimal valueOf(double v) { return new BigDecimal(Double.toString(v)); }

    private BigInteger scaledTo(int s) {
        BigInteger u = unscaled;
        for (int i = scale; i < s; i++) u = u.multiply(BigInteger.TEN);
        return u;
    }
    public int compareTo(BigDecimal o) {
        int s = Math.max(scale, o.scale);
        return scaledTo(s).compareTo(o.scaledTo(s));
    }
    public boolean equals(Object o) { return o instanceof BigDecimal d && d.scale == scale && d.unscaled.equals(unscaled); }
    public int hashCode() { return 31 * unscaled.hashCode() + scale; }
    public int scale() { return scale; }
    public int signum() { return unscaled.signum(); }
    public BigInteger unscaledValue() { return unscaled; }
    public BigInteger toBigInteger() {
        BigInteger u = unscaled;
        int[] rem = new int[1];
        for (int i = 0; i < scale; i++) {
            BigInteger q = new BigInteger(u.signum, BigInteger.divSmall(u.mag, 10, rem));
            u = q;
        }
        return u;
    }
    public long longValue() { return toBigInteger().longValue(); }
    public int intValue() { return (int) longValue(); }
    public double doubleValue() { return Double.parseDouble(toString()); }
    public float floatValue() { return (float) doubleValue(); }
    public String toString() {
        String d = unscaled.abs().toString();
        if (scale > 0) {
            while (d.length() <= scale) d = "0" + d;
            d = d.substring(0, d.length() - scale) + "." + d.substring(d.length() - scale);
        }
        return unscaled.signum() < 0 ? "-" + d : d;
    }
}
