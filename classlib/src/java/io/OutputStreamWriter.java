/* jvmrecomp classlib -- our own java.io.OutputStreamWriter (MIT): UTF-8, or
 * ISO-8859-1 / US-ASCII when named; an unpaired surrogate becomes '?'. */
package java.io;

public class OutputStreamWriter extends Writer {
    private final OutputStream out;
    private final int limit;    /* 0: UTF-8; else the highest char kept as is */
    private int high = -1;
    public OutputStreamWriter(OutputStream out) { this.out = out; limit = 0; }
    public OutputStreamWriter(OutputStream out, String charset) {
        this.out = out;
        limit = limitOf(charset);
    }
    /* the runtime's Charsets are bare markers: compare them by identity */
    public OutputStreamWriter(OutputStream out, java.nio.charset.Charset cs) {
        this.out = out;
        limit = cs == java.nio.charset.StandardCharsets.ISO_8859_1 ? 0xff : cs == java.nio.charset.StandardCharsets.US_ASCII ? 0x7f : 0;
    }
    private static int limitOf(String n) {
        n = n.toUpperCase();
        if (n.equals("ISO-8859-1") || n.equals("ISO8859_1") || n.equals("LATIN1")) return 0xff;
        if (n.equals("US-ASCII") || n.equals("ASCII")) return 0x7f;
        return 0;
    }
    public String getEncoding() { return limit == 0xff ? "ISO8859_1" : limit == 0x7f ? "ASCII" : "UTF8"; }

    /* encodes c into b at k; returns the new k */
    private int put(int c, byte[] b, int k) {
        if (limit != 0) { b[k++] = (byte) (c <= limit ? c : '?'); return k; }
        if (high >= 0) {
            int h = high;
            high = -1;
            if (c >= 0xdc00 && c <= 0xdfff) {
                int cp = 0x10000 + ((h - 0xd800) << 10) + (c - 0xdc00);
                b[k++] = (byte) (0xf0 | (cp >> 18));
                b[k++] = (byte) (0x80 | ((cp >> 12) & 0x3f));
                b[k++] = (byte) (0x80 | ((cp >> 6) & 0x3f));
                b[k++] = (byte) (0x80 | (cp & 0x3f));
                return k;
            }
            b[k++] = '?';
        }
        if (c < 0x80) b[k++] = (byte) c;
        else if (c < 0x800) { b[k++] = (byte) (0xc0 | (c >> 6)); b[k++] = (byte) (0x80 | (c & 0x3f)); }
        else if (c >= 0xd800 && c <= 0xdbff) high = c;
        else if (c >= 0xdc00 && c <= 0xdfff) b[k++] = '?';
        else {
            b[k++] = (byte) (0xe0 | (c >> 12));
            b[k++] = (byte) (0x80 | ((c >> 6) & 0x3f));
            b[k++] = (byte) (0x80 | (c & 0x3f));
        }
        return k;
    }
    public synchronized void write(char[] cbuf, int off, int len) throws IOException {
        byte[] b = new byte[Math.min(len, 2048) * 4 + 8];
        int k = 0;
        for (int i = 0; i < len; i++) {
            k = put(cbuf[off + i], b, k);
            if (k > b.length - 8) { out.write(b, 0, k); k = 0; }
        }
        if (k > 0) out.write(b, 0, k);
    }
    public void write(String s) throws IOException { write(s.toCharArray(), 0, s.length()); }
    public void write(int c) throws IOException { write(new char[] { (char) c }, 0, 1); }
    public Writer append(CharSequence s) throws IOException { write(String.valueOf(s)); return this; }
    public void flush() throws IOException { out.flush(); }
    public void close() throws IOException { flush(); out.close(); }
}
