/* jvmrecomp classlib -- our own java.nio.charset.CharsetEncoder (MIT):
 * UTF-8, ISO-8859-1 and US-ASCII, with the JDK's error actions (REPORT
 * by default) and replacement. */
package java.nio.charset;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;

public class CharsetEncoder {
    private final Charset cs;
    private final int limit;          /* 0: UTF-8, else the highest char the charset maps */
    private byte[] replacement = { (byte) '?' };
    private CodingErrorAction malformed = CodingErrorAction.REPORT, unmappable = CodingErrorAction.REPORT;

    CharsetEncoder(Charset cs, int limit) { this.cs = cs; this.limit = limit; }

    public final Charset charset() { return cs; }
    public final float averageBytesPerChar() { return limit == 0 ? 1.1f : 1.0f; }
    public final float maxBytesPerChar() { return limit == 0 ? 3.0f : 1.0f; }
    public final byte[] replacement() { return replacement.clone(); }
    public final CharsetEncoder replaceWith(byte[] r) {
        if (r == null) throw new IllegalArgumentException("Null replacement");
        if (r.length == 0) throw new IllegalArgumentException("Empty replacement");
        replacement = r.clone();
        return this;
    }
    public CodingErrorAction malformedInputAction() { return malformed; }
    public CodingErrorAction unmappableCharacterAction() { return unmappable; }
    public final CharsetEncoder onMalformedInput(CodingErrorAction a) {
        if (a == null) throw new IllegalArgumentException("Null action");
        malformed = a;
        return this;
    }
    public final CharsetEncoder onUnmappableCharacter(CodingErrorAction a) {
        if (a == null) throw new IllegalArgumentException("Null action");
        unmappable = a;
        return this;
    }
    public final CharsetEncoder reset() { return this; }
    public final CoderResult flush(ByteBuffer out) { return CoderResult.UNDERFLOW; }

    public boolean canEncode(char c) {
        if (Character.isSurrogate(c)) return false;
        return limit == 0 || c <= limit;
    }
    public boolean canEncode(CharSequence s) {
        int n = s.length();
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (limit != 0) { if (c > limit) return false; continue; }
            if (Character.isHighSurrogate(c)) {
                if (i + 1 < n && Character.isLowSurrogate(s.charAt(i + 1))) { i++; continue; }
                return false;
            }
            if (Character.isLowSurrogate(c)) return false;
        }
        return true;
    }

    /* applies the error's action: null to go on, or the result to return
     * (the input is left at the error) */
    private CoderResult error(CoderResult r, CharBuffer in, int at, ByteBuffer out) {
        CodingErrorAction a = r.isMalformed() ? malformed : unmappable;
        if (a == CodingErrorAction.REPORT) { in.position(at); return r; }
        if (a == CodingErrorAction.REPLACE) {
            if (out.remaining() < replacement.length) { in.position(at); return CoderResult.OVERFLOW; }
            for (byte b : replacement) out.put(b);
        }
        in.position(at + r.length());
        return null;
    }

    public final CoderResult encode(CharBuffer in, ByteBuffer out, boolean endOfInput) {
        while (in.hasRemaining()) {
            int at = in.position();
            char c = in.get();
            if (limit != 0) {
                if (Character.isSurrogate(c)) {
                    boolean pair = Character.isHighSurrogate(c) && in.hasRemaining() && Character.isLowSurrogate(in.get(at + 1));
                    if (Character.isHighSurrogate(c) && !in.hasRemaining() && !endOfInput) { in.position(at); return CoderResult.UNDERFLOW; }
                    CoderResult r = error(pair ? CoderResult.unmappableForLength(2) : CoderResult.malformedForLength(1), in, at, out);
                    if (r != null) return r;
                    continue;
                }
                if (c > limit) {
                    CoderResult r = error(CoderResult.unmappableForLength(1), in, at, out);
                    if (r != null) return r;
                    continue;
                }
                if (!out.hasRemaining()) { in.position(at); return CoderResult.OVERFLOW; }
                out.put((byte) c);
                continue;
            }
            int cp = c;
            if (Character.isHighSurrogate(c)) {
                if (!in.hasRemaining()) {
                    if (!endOfInput) { in.position(at); return CoderResult.UNDERFLOW; }
                    CoderResult r = error(CoderResult.malformedForLength(1), in, at, out);
                    if (r != null) return r;
                    continue;
                }
                char d = in.get();
                if (!Character.isLowSurrogate(d)) {
                    CoderResult r = error(CoderResult.malformedForLength(1), in, at, out);
                    if (r != null) return r;
                    continue;
                }
                cp = Character.toCodePoint(c, d);
            } else if (Character.isLowSurrogate(c)) {
                CoderResult r = error(CoderResult.malformedForLength(1), in, at, out);
                if (r != null) return r;
                continue;
            }
            int n = cp < 0x80 ? 1 : cp < 0x800 ? 2 : cp < 0x10000 ? 3 : 4;
            if (out.remaining() < n) { in.position(at); return CoderResult.OVERFLOW; }
            switch (n) {
                case 1: out.put((byte) cp); break;
                case 2: out.put((byte) (0xc0 | (cp >> 6))); out.put((byte) (0x80 | (cp & 0x3f))); break;
                case 3:
                    out.put((byte) (0xe0 | (cp >> 12))); out.put((byte) (0x80 | ((cp >> 6) & 0x3f))); out.put((byte) (0x80 | (cp & 0x3f)));
                    break;
                default:
                    out.put((byte) (0xf0 | (cp >> 18))); out.put((byte) (0x80 | ((cp >> 12) & 0x3f)));
                    out.put((byte) (0x80 | ((cp >> 6) & 0x3f))); out.put((byte) (0x80 | (cp & 0x3f)));
            }
        }
        return CoderResult.UNDERFLOW;
    }

    public final ByteBuffer encode(CharBuffer in) throws CharacterCodingException {
        ByteBuffer out = ByteBuffer.allocate(Math.max(16, (int) (in.remaining() * maxBytesPerChar())));
        for (;;) {
            CoderResult r = encode(in, out, true);
            if (r.isUnderflow()) break;
            if (r.isOverflow()) {
                ByteBuffer bigger = ByteBuffer.allocate(out.capacity() * 2 + 16);
                out.flip();
                bigger.put(out);
                out = bigger;
                continue;
            }
            r.throwException();
        }
        out.flip();
        return out;
    }
}
