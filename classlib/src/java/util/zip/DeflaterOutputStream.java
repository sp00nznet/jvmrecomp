/* jvmrecomp classlib -- our own java.util.zip.DeflaterOutputStream (MIT). */
package java.util.zip;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class DeflaterOutputStream extends FilterOutputStream {
    protected Deflater def;
    protected byte[] buf;
    private boolean closed, ownDeflater;
    private final boolean syncFlush;

    public DeflaterOutputStream(OutputStream out, Deflater def, int size, boolean syncFlush) {
        super(out);
        if (out == null || def == null) throw new NullPointerException();
        if (size <= 0) throw new IllegalArgumentException("buffer size <= 0");
        this.def = def;
        this.buf = new byte[size];
        this.syncFlush = syncFlush;
    }
    public DeflaterOutputStream(OutputStream out, Deflater def, int size) { this(out, def, size, false); }
    public DeflaterOutputStream(OutputStream out, Deflater def, boolean syncFlush) { this(out, def, 512, syncFlush); }
    public DeflaterOutputStream(OutputStream out, Deflater def) { this(out, def, 512, false); }
    public DeflaterOutputStream(OutputStream out, boolean syncFlush) { this(out, new Deflater(), 512, syncFlush); ownDeflater = true; }
    public DeflaterOutputStream(OutputStream out) { this(out, false); }

    public void write(int b) throws IOException { write(new byte[] { (byte) b }, 0, 1); }
    public void write(byte[] b, int off, int len) throws IOException {
        if (def.finished()) throw new IOException("write beyond end of stream");
        if (off < 0 || len < 0 || off > b.length - len) throw new IndexOutOfBoundsException();
        if (len == 0) return;
        if (!def.finished()) {
            def.setInput(b, off, len);
            while (!def.needsInput()) deflate();
        }
    }
    protected void deflate() throws IOException {
        int n = def.deflate(buf, 0, buf.length);
        if (n > 0) out.write(buf, 0, n);
    }
    public void finish() throws IOException {
        if (!def.finished()) {
            def.finish();
            while (!def.finished()) deflate();
        }
    }
    public void flush() throws IOException {
        if (syncFlush && !def.finished()) {
            int n;
            while ((n = def.deflate(buf, 0, buf.length, Deflater.SYNC_FLUSH)) > 0) out.write(buf, 0, n);
        }
        out.flush();
    }
    public void close() throws IOException {
        if (closed) return;
        closed = true;
        try { finish(); } finally {
            if (ownDeflater) def.end();
            out.close();
        }
    }
}
