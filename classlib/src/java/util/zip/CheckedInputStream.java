/* jvmrecomp classlib -- our own java.util.zip.CheckedInputStream (MIT). */
package java.util.zip;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class CheckedInputStream extends FilterInputStream {
    private final Checksum cksum;
    public CheckedInputStream(InputStream in, Checksum cksum) { super(in); this.cksum = cksum; }
    public int read() throws IOException {
        int b = in.read();
        if (b != -1) cksum.update(b);
        return b;
    }
    public int read(byte[] buf, int off, int len) throws IOException {
        int n = in.read(buf, off, len);
        if (n > 0) cksum.update(buf, off, n);
        return n;
    }
    public long skip(long n) throws IOException {
        byte[] buf = new byte[512];
        long total = 0;
        while (total < n) {
            int k = read(buf, 0, (int) Math.min(buf.length, n - total));
            if (k < 0) break;
            total += k;
        }
        return total;
    }
    public Checksum getChecksum() { return cksum; }
}
