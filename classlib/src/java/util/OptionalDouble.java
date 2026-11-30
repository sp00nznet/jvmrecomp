/* jvmrecomp classlib -- our own java.util.OptionalDouble (MIT). */
package java.util;

public final class OptionalDouble {
    private static final OptionalDouble EMPTY = new OptionalDouble(false, 0);
    private final boolean present;
    private final double value;
    private OptionalDouble(boolean p, double v) { present = p; value = v; }
    public static OptionalDouble empty() { return EMPTY; }
    public static OptionalDouble of(double v) { return new OptionalDouble(true, v); }
    public boolean isPresent() { return present; }
    public boolean isEmpty() { return !present; }
    public double getAsDouble() { if (!present) throw new NoSuchElementException("No value present"); return value; }
    public double orElse(double other) { return present ? value : other; }
}
