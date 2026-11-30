/* jvmrecomp classlib -- our own java.nio.charset.CoderResult (MIT). */
package java.nio.charset;

public class CoderResult {
    private static final int UNDER = 0, OVER = 1, MALFORMED = 2, UNMAPPABLE = 3;
    public static final CoderResult UNDERFLOW = new CoderResult(UNDER, 0);
    public static final CoderResult OVERFLOW = new CoderResult(OVER, 0);
    private final int type, length;
    private CoderResult(int type, int length) { this.type = type; this.length = length; }

    public static CoderResult malformedForLength(int length) {
        if (length <= 0) throw new IllegalArgumentException("Non-positive length");
        return new CoderResult(MALFORMED, length);
    }
    public static CoderResult unmappableForLength(int length) {
        if (length <= 0) throw new IllegalArgumentException("Non-positive length");
        return new CoderResult(UNMAPPABLE, length);
    }
    public boolean isUnderflow() { return type == UNDER; }
    public boolean isOverflow() { return type == OVER; }
    public boolean isError() { return type >= MALFORMED; }
    public boolean isMalformed() { return type == MALFORMED; }
    public boolean isUnmappable() { return type == UNMAPPABLE; }
    public int length() {
        if (!isError()) throw new UnsupportedOperationException();
        return length;
    }
    public void throwException() throws CharacterCodingException {
        switch (type) {
            case UNDER: throw new java.nio.BufferUnderflowException();
            case OVER: throw new java.nio.BufferOverflowException();
            case MALFORMED: throw new MalformedInputException(length);
            default: throw new UnmappableCharacterException(length);
        }
    }
    public String toString() {
        String n = type == UNDER ? "UNDERFLOW" : type == OVER ? "OVERFLOW" : type == MALFORMED ? "MALFORMED" : "UNMAPPABLE";
        return isError() ? n + "[" + length + "]" : n;
    }
}
