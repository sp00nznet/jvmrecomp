/* jvmrecomp classlib -- our own java.nio.charset.Charset (MIT): named
 * instances for forName/defaultCharset and their names. The runtime's
 * String(byte[], Charset)/getBytes(Charset) treat all text as UTF-8;
 * OutputStreamWriter tells Latin-1/ASCII apart by identity.
 * ponytail: no encoders or decoders yet. */
package java.nio.charset;

import java.util.Locale;

public abstract class Charset implements Comparable<Charset> {
    private final String name;
    private final String[] aliases;

    protected Charset(String canonicalName, String[] aliases) {
        this.name = canonicalName;
        this.aliases = aliases == null ? new String[0] : aliases;
    }

    static final class Std extends Charset {
        Std(String n, String... a) { super(n, a); }
    }

    private static Charset lookup(String n) {
        if (n == null) throw new IllegalArgumentException("Null charset name");
        Charset[] all = { StandardCharsets.UTF_8, StandardCharsets.ISO_8859_1, StandardCharsets.US_ASCII,
                          StandardCharsets.UTF_16, StandardCharsets.UTF_16BE, StandardCharsets.UTF_16LE };
        for (Charset c : all) {
            if (c.name.equalsIgnoreCase(n)) return c;
            for (String a : c.aliases) if (a.equalsIgnoreCase(n)) return c;
        }
        return null;
    }
    public static Charset forName(String charsetName) {
        Charset c = lookup(charsetName);
        if (c == null) throw new UnsupportedCharsetException(charsetName);
        return c;
    }
    public static Charset forName(String charsetName, Charset fallback) {
        Charset c = lookup(charsetName);
        return c != null ? c : fallback;
    }
    public static boolean isSupported(String charsetName) { return lookup(charsetName) != null; }
    public static Charset defaultCharset() { return StandardCharsets.UTF_8; }

    public final String name() { return name; }
    public String displayName() { return name; }
    public String displayName(Locale l) { return name; }
    public final java.util.Set<String> aliases() {
        java.util.HashSet<String> s = new java.util.HashSet<>();
        for (String a : aliases) s.add(a);
        return s;
    }
    public final boolean isRegistered() { return true; }
    public boolean canEncode() { return true; }
    /* 0: UTF-8; else the highest char the charset maps */
    private int limit() {
        if (this == StandardCharsets.ISO_8859_1) return 0xff;
        if (this == StandardCharsets.US_ASCII) return 0x7f;
        if (this == StandardCharsets.UTF_8) return 0;
        throw new UnsupportedOperationException(name + " coders");    /* ponytail: no UTF-16 coders yet */
    }
    public CharsetEncoder newEncoder() { return new CharsetEncoder(this, limit()); }
    public CharsetDecoder newDecoder() { return new CharsetDecoder(this, limit()); }
    public final java.nio.ByteBuffer encode(java.nio.CharBuffer cb) {
        try {
            return newEncoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE).encode(cb);
        } catch (CharacterCodingException e) { throw new Error(e); }
    }
    public final java.nio.ByteBuffer encode(String s) { return encode(java.nio.CharBuffer.wrap(s)); }
    public final java.nio.CharBuffer decode(java.nio.ByteBuffer bb) {
        try {
            return newDecoder().onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPLACE).decode(bb);
        } catch (CharacterCodingException e) { throw new Error(e); }
    }
    public final int compareTo(Charset that) { return name.compareToIgnoreCase(that.name); }
    public final int hashCode() { return name.hashCode(); }
    public final boolean equals(Object o) { return o instanceof Charset && name.equals(((Charset) o).name); }
    public final String toString() { return name; }
}
