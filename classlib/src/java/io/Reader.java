/* jvmrecomp classlib -- our own java.io.Reader (MIT). */
package java.io;

public abstract class Reader implements Closeable, Readable {
    protected Reader() {}
    public abstract int read(char[] buf, int off, int len) throws IOException;
    public int read() throws IOException {
        char[] c = new char[1];
        return read(c, 0, 1) <= 0 ? -1 : c[0];
    }
    public int read(char[] buf) throws IOException { return read(buf, 0, buf.length); }
    /* Readable */
    public int read(java.nio.CharBuffer target) throws IOException {
        int n = target.remaining();
        if (n == 0) return 0;
        char[] c = new char[n];
        int k = read(c, 0, n);
        if (k > 0) target.put(c, 0, k);
        return k;
    }
    public long skip(long n) throws IOException {
        if (n < 0) throw new IllegalArgumentException("skip value is negative");
        char[] c = new char[(int) Math.min(n, 8192)];
        long left = n;
        while (left > 0) {
            int k = read(c, 0, (int) Math.min(left, c.length));
            if (k < 0) break;
            left -= k;
        }
        return n - left;
    }
    public boolean ready() throws IOException { return false; }
    public boolean markSupported() { return false; }
    public void mark(int limit) throws IOException { throw new IOException("mark() not supported"); }
    public void reset() throws IOException { throw new IOException("reset() not supported"); }
    public long transferTo(Writer out) throws IOException {
        char[] c = new char[8192];
        long t = 0;
        int k;
        while ((k = read(c, 0, c.length)) >= 0) { out.write(c, 0, k); t += k; }
        return t;
    }
    public void close() throws IOException {}
}
