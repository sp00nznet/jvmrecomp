/* jvmrecomp classlib -- our own java.util.HexFormat (MIT): lower or upper
 * case hex with a delimiter; no prefix/suffix. */
package java.util;

public final class HexFormat {
    private final String delimiter;
    private final boolean upper;
    private HexFormat(String d, boolean u) { delimiter = d; upper = u; }
    public static HexFormat of() { return new HexFormat("", false); }
    public static HexFormat ofDelimiter(String d) { return new HexFormat(d, false); }
    public HexFormat withUpperCase() { return new HexFormat(delimiter, true); }
    public HexFormat withLowerCase() { return new HexFormat(delimiter, false); }
    public String delimiter() { return delimiter; }
    public boolean isUpperCase() { return upper; }
    public String formatHex(byte[] b) { return formatHex(b, 0, b.length); }
    public String formatHex(byte[] b, int from, int to) {
        String digits = upper ? "0123456789ABCDEF" : "0123456789abcdef";
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to; i++) {
            if (i > from) sb.append(delimiter);
            sb.append(digits.charAt((b[i] >> 4) & 15)).append(digits.charAt(b[i] & 15));
        }
        return sb.toString();
    }
    public String toHexDigits(byte v) { return formatHex(new byte[] { v }); }
    public byte[] parseHex(CharSequence s) {
        String t = s.toString();
        int step = 2 + delimiter.length();
        int n = t.isEmpty() ? 0 : (t.length() + delimiter.length()) / step;
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) out[i] = (byte) Integer.parseInt(t.substring(i * step, i * step + 2), 16);
        return out;
    }
}
