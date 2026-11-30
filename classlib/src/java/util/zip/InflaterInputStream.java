/* jvmrecomp classlib -- our own java.util.zip.InflaterInputStream (MIT). */
package java.util.zip;

import java.io.EOFException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class InflaterInputStream extends FilterInputStream {
    protected Inflater inf;
    protected byte[] buf;
    protected int len;
    private boolean closed, eof, ownInflater;

    public InflaterInputStream(InputStream in, Inflater inf, int size) {
        super(in);
        if (in == null || inf == null) throw new NullPointerException();
        if (size <= 0) throw new IllegalArgumentException("buffer size <= 0");
        this.inf = inf;
        buf = new byte[size];
    }
    public InflaterInputStream(InputStream in, Inflater inf) { this(in, inf, 512); }
    public InflaterInputStream(InputStream in) { this(in, new Inflater(), 512); ownInflater = true; }

    private void open() throws IOException { if (closed) throw new IOException("Stream closed"); }
    public int read() throws IOException {
        byte[] b = new byte[1];
        return read(b, 0, 1) == -1 ? -1 : b[0] & 0xff;
    }
    public int read(byte[] b, int off, int n) throws IOException {
        open();
        if (off < 0 || n < 0 || off > b.length - n) throw new IndexOutOfBoundsException();
        if (n == 0) return 0;
        try {
            int k;
            while ((k = inf.inflate(b, off, n)) == 0) {
                if (inf.finished() || inf.needsDictionary()) { eof = true; return -1; }
                if (inf.needsInput()) fill();
            }
            return k;
        } catch (DataFormatException e) {
            String m = e.getMessage();
            throw new ZipException(m != null ? m : "Invalid ZLIB data format");
        }
    }
    protected void fill() throws IOException {
        open();
        len = in.read(buf, 0, buf.length);
        if (len == -1) throw new EOFException("Unexpected end of ZLIB input stream");
        inf.setInput(buf, 0, len);
    }
    public int available() throws IOException { open(); return eof ? 0 : 1; }
    public long skip(long n) throws IOException {
        if (n < 0) throw new IllegalArgumentException("negative skip length");
        byte[] b = new byte[512];
        long total = 0;
        while (total < n) {
            int k = read(b, 0, (int) Math.min(b.length, n - total));
            if (k == -1) { eof = true; break; }
            total += k;
        }
        return total;
    }
    public void close() throws IOException {
        if (closed) return;
        if (ownInflater) inf.end();
        in.close();
        closed = true;
    }
    public boolean markSupported() { return false; }
}
