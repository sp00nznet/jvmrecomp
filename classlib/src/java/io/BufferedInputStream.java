/* jvmrecomp classlib -- our own java.io.BufferedInputStream (MIT). */
package java.io;

public class BufferedInputStream extends FilterInputStream {
    protected byte[] buf;
    protected int count, pos;
    protected int markpos = -1, marklimit;
    public BufferedInputStream(InputStream in) { this(in, 8192); }
    public BufferedInputStream(InputStream in, int size) {
        super(in);
        if (size <= 0) throw new IllegalArgumentException("Buffer size <= 0");
        buf = new byte[size];
    }
    private InputStream src() throws IOException { if (in == null) throw new IOException("Stream closed"); return in; }
    /* refill after pos, keeping the marked bytes while the mark is valid */
    private int fill() throws IOException {
        if (markpos < 0) pos = count = 0;
        else if (pos >= buf.length) {
            if (markpos > 0) {
                int keep = pos - markpos;
                System.arraycopy(buf, markpos, buf, 0, keep);
                pos = count = keep;
                markpos = 0;
            } else if (buf.length < marklimit) {
                byte[] nb = new byte[Math.min(Math.max(buf.length * 2, buf.length + 1), Math.max(marklimit, buf.length + 1))];
                System.arraycopy(buf, 0, nb, 0, pos);
                buf = nb;
            } else { markpos = -1; pos = count = 0; }
        }
        int n = src().read(buf, pos, buf.length - pos);
        if (n > 0) count = pos + n;
        return n;
    }
    public synchronized int read() throws IOException {
        if (pos >= count && fill() <= 0) return -1;
        return buf[pos++] & 0xff;
    }
    private int read1(byte[] b, int off, int len) throws IOException {
        if (pos >= count) {
            if (len >= buf.length && markpos < 0) return src().read(b, off, len);
            if (fill() <= 0) return -1;
        }
        int n = Math.min(count - pos, len);
        System.arraycopy(buf, pos, b, off, n);
        pos += n;
        return n;
    }
    public synchronized int read(byte[] b, int off, int len) throws IOException {
        if (len == 0) { src(); return 0; }
        int n = read1(b, off, len);
        if (n <= 0) return n;
        /* keep going while the source has bytes ready, as the JDK does */
        while (n < len && src().available() > 0) {
            int k = read1(b, off + n, len - n);
            if (k <= 0) break;
            n += k;
        }
        return n;
    }
    public synchronized long skip(long n) throws IOException {
        if (n <= 0) return 0;
        long avail = count - pos;
        if (avail <= 0) {
            if (markpos < 0) return src().skip(n);
            if (fill() <= 0) return 0;
            avail = count - pos;
        }
        long k = Math.min(avail, n);
        pos += (int) k;
        return k;
    }
    public synchronized int available() throws IOException {
        int a = count - pos, b = src().available();
        return a > Integer.MAX_VALUE - b ? Integer.MAX_VALUE : a + b;
    }
    public boolean markSupported() { return true; }
    public synchronized void mark(int limit) { marklimit = limit; markpos = pos; }
    public synchronized void reset() throws IOException {
        src();
        if (markpos < 0) throw new IOException("Resetting to invalid mark");
        pos = markpos;
    }
    public void close() throws IOException {
        InputStream i = in;
        in = null;
        buf = null;
        if (i != null) i.close();
    }
}
