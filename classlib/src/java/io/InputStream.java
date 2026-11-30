/* jvmrecomp classlib -- our own java.io.InputStream (MIT). */
package java.io;

public abstract class InputStream implements Closeable {
    public InputStream() {}
    public static InputStream nullInputStream() {
        return new InputStream() {
            private boolean closed;
            public int read() throws IOException { if (closed) throw new IOException("Stream closed"); return -1; }
            public void close() { closed = true; }
        };
    }
    public abstract int read() throws IOException;
    public int read(byte[] b) throws IOException { return read(b, 0, b.length); }
    public int read(byte[] b, int off, int len) throws IOException {
        if (len == 0) return 0;
        int c = read();
        if (c < 0) return -1;
        b[off] = (byte) c;
        int i = 1;
        for (; i < len; i++) {
            c = read();
            if (c < 0) break;
            b[off + i] = (byte) c;
        }
        return i;
    }
    public long skip(long n) throws IOException {
        long k = 0;
        while (k < n && read() >= 0) k++;
        return k;
    }
    public int available() throws IOException { return 0; }
    public void close() throws IOException {}
    public byte[] readAllBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = read(buf, 0, buf.length)) > 0) out.write(buf, 0, n);
        return out.toByteArray();
    }
}
