/* jvmrecomp classlib -- our own java.io.InputStreamReader (MIT). */
package java.io;

/* UTF-8 only (surrogate pairs for 4-byte sequences) */
public class InputStreamReader extends Reader {
    private final InputStream in;
    private int pending = -1;
    public InputStreamReader(InputStream in) { this.in = in; }
    public InputStreamReader(InputStream in, String charset) { this.in = in; }
    public InputStreamReader(InputStream in, java.nio.charset.Charset cs) { this.in = in; }

    private int cont() throws IOException { int c = in.read(); return c < 0 ? 0 : c & 0x3f; }

    public int read() throws IOException {
        if (pending >= 0) { int p = pending; pending = -1; return p; }
        int c = in.read();
        if (c < 0) return -1;
        if (c < 0x80) return c;
        if ((c & 0xe0) == 0xc0) return ((c & 0x1f) << 6) | cont();
        if ((c & 0xf0) == 0xe0) return ((c & 0x0f) << 12) | (cont() << 6) | cont();
        int cp = ((c & 0x07) << 18) | (cont() << 12) | (cont() << 6) | cont();
        cp -= 0x10000;
        pending = 0xdc00 | (cp & 0x3ff);
        return 0xd800 | (cp >> 10);
    }

    public int read(char[] buf, int off, int len) throws IOException {
        int n = 0;
        while (n < len) {
            int c = read();
            if (c < 0) break;
            buf[off + n++] = (char) c;
        }
        return n == 0 && len > 0 ? -1 : n;
    }
    public void close() throws IOException { in.close(); }
}
