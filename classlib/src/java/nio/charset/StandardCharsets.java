/* jvmrecomp classlib -- our own java.nio.charset.StandardCharsets (MIT). */
package java.nio.charset;

public final class StandardCharsets {
    private StandardCharsets() {}
    public static final Charset US_ASCII = new Charset.Std("US-ASCII", "ASCII", "us", "646", "iso-ir-6", "cp367", "ascii7", "default");
    public static final Charset ISO_8859_1 = new Charset.Std("ISO-8859-1", "ISO8859_1", "8859_1", "latin1", "l1", "ISO8859-1", "iso-ir-100", "cp819");
    public static final Charset UTF_8 = new Charset.Std("UTF-8", "UTF8", "unicode-1-1-utf-8");
    public static final Charset UTF_16BE = new Charset.Std("UTF-16BE", "UTF_16BE", "X-UTF-16BE", "UnicodeBigUnmarked");
    public static final Charset UTF_16LE = new Charset.Std("UTF-16LE", "UTF_16LE", "X-UTF-16LE", "UnicodeLittleUnmarked");
    public static final Charset UTF_16 = new Charset.Std("UTF-16", "UTF_16", "utf16", "unicode", "UnicodeBig");
}
