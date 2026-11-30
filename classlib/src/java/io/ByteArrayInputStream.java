/* jvmrecomp classlib -- our own java.io.ByteArrayInputStream (MIT). */
package java.io;

public class ByteArrayInputStream extends InputStream {
    protected byte[] buf;
    protected int pos, count;
    public ByteArrayInputStream(byte[] b) { buf = b; count = b.length; }
    public ByteArrayInputStream(byte[] b, int off, int len) { buf = b; pos = off; count = Math.min(off + len, b.length); }
    public int read() { return pos < count ? buf[pos++] & 0xff : -1; }
    public int read(byte[] b, int off, int len) {
        if (pos >= count) return -1;
        int n = Math.min(len, count - pos);
        System.arraycopy(buf, pos, b, off, n);
        pos += n;
        return n;
    }
    public int available() { return count - pos; }
    public long skip(long n) { long k = Math.min(n, count - pos); pos += (int) k; return k; }
}
