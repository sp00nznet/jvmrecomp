/* jvmrecomp classlib -- our own java.nio.charset.CharsetDecoder (MIT):
 * UTF-8 (with the JDK's malformed-input lengths for the common cases),
 * ISO-8859-1 and US-ASCII; REPORT by default, "�" as replacement. */
package java.nio.charset;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;

public class CharsetDecoder {
    private final Charset cs;
    private final int limit;          /* 0: UTF-8, else the highest byte the charset maps */
    private String replacement = "�";
    private CodingErrorAction malformed = CodingErrorAction.REPORT, unmappable = CodingErrorAction.REPORT;

    CharsetDecoder(Charset cs, int limit) { this.cs = cs; this.limit = limit; }

    public final Charset charset() { return cs; }
    public final float averageCharsPerByte() { return 1.0f; }
    public final float maxCharsPerByte() { return 1.0f; }
    public final String replacement() { return replacement; }
    public final CharsetDecoder replaceWith(String r) {
        if (r == null) throw new IllegalArgumentException("Null replacement");
        if (r.isEmpty()) throw new IllegalArgumentException("Empty replacement");
        replacement = r;
        return this;
    }
    public CodingErrorAction malformedInputAction() { return malformed; }
    public CodingErrorAction unmappableCharacterAction() { return unmappable; }
    public final CharsetDecoder onMalformedInput(CodingErrorAction a) {
        if (a == null) throw new IllegalArgumentException("Null action");
        malformed = a;
        return this;
    }
    public final CharsetDecoder onUnmappableCharacter(CodingErrorAction a) {
        if (a == null) throw new IllegalArgumentException("Null action");
        unmappable = a;
        return this;
    }
    public final CharsetDecoder reset() { return this; }
    public final CoderResult flush(CharBuffer out) { return CoderResult.UNDERFLOW; }

    private CoderResult error(CoderResult r, ByteBuffer in, int at, CharBuffer out) {
        CodingErrorAction a = r.isMalformed() ? malformed : unmappable;
        if (a == CodingErrorAction.REPORT) { in.position(at); return r; }
        if (a == CodingErrorAction.REPLACE) {
            if (out.remaining() < replacement.length()) { in.position(at); return CoderResult.OVERFLOW; }
            out.put(replacement);
        }
        in.position(at + r.length());
        return null;
    }
    private static boolean cont(int b) { return (b & 0xc0) == 0x80; }

    public final CoderResult decode(ByteBuffer in, CharBuffer out, boolean endOfInput) {
        while (in.hasRemaining()) {
            int at = in.position();
            int b = in.get() & 0xff;
            if (limit != 0) {
                if (b > limit) {
                    CoderResult r = error(CoderResult.malformedForLength(1), in, at, out);
                    if (r != null) return r;
                    continue;
                }
                if (!out.hasRemaining()) { in.position(at); return CoderResult.OVERFLOW; }
                out.put((char) b);
                continue;
            }
            if (b < 0x80) {
                if (!out.hasRemaining()) { in.position(at); return CoderResult.OVERFLOW; }
                out.put((char) b);
                continue;
            }
            int n = b >= 0xc2 && b <= 0xdf ? 2 : b >= 0xe0 && b <= 0xef ? 3 : b >= 0xf0 && b <= 0xf4 ? 4 : 0;
            if (n == 0) {
                CoderResult r = error(CoderResult.malformedForLength(1), in, at, out);
                if (r != null) return r;
                continue;
            }
            /* how many of the continuation bytes are there and valid */
            int lo = 0x80, hi = 0xbf;
            if (b == 0xe0) lo = 0xa0; else if (b == 0xed) hi = 0x9f; else if (b == 0xf0) lo = 0x90; else if (b == 0xf4) hi = 0x8f;
            int good = 1, cp = n == 2 ? b & 0x1f : n == 3 ? b & 0x0f : b & 0x07;
            boolean bad = false;
            while (good < n) {
                if (at + good >= in.limit()) break;
                int c = in.get(at + good) & 0xff;
                if (good == 1 ? (c < lo || c > hi) : !cont(c)) { bad = true; break; }
                cp = (cp << 6) | (c & 0x3f);
                good++;
            }
            if (!bad && good < n) {
                if (!endOfInput) { in.position(at); return CoderResult.UNDERFLOW; }
                bad = true;
            }
            if (bad) {
                CoderResult r = error(CoderResult.malformedForLength(good), in, at, out);
                if (r != null) return r;
                continue;
            }
            int need = cp >= 0x10000 ? 2 : 1;
            if (out.remaining() < need) { in.position(at); return CoderResult.OVERFLOW; }
            if (need == 2) { out.put(Character.highSurrogate(cp)); out.put(Character.lowSurrogate(cp)); }
            else out.put((char) cp);
            in.position(at + n);
        }
        return CoderResult.UNDERFLOW;
    }

    public final CharBuffer decode(ByteBuffer in) throws CharacterCodingException {
        CharBuffer out = CharBuffer.allocate(Math.max(16, in.remaining()));
        for (;;) {
            CoderResult r = decode(in, out, true);
            if (r.isUnderflow()) break;
            if (r.isOverflow()) {
                CharBuffer bigger = CharBuffer.allocate(out.capacity() * 2 + 16);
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
