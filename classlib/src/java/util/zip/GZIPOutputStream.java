/* jvmrecomp classlib -- our own java.util.zip.GZIPOutputStream (MIT): RFC 1952. */
package java.util.zip;

import java.io.IOException;
import java.io.OutputStream;

public class GZIPOutputStream extends DeflaterOutputStream {
    protected CRC32 crc = new CRC32();
    private boolean trailerDone;

    public GZIPOutputStream(OutputStream out, int size, boolean syncFlush) throws IOException {
        super(out, new Deflater(Deflater.DEFAULT_COMPRESSION, true), size, syncFlush);
        out.write(new byte[] { 0x1f, (byte) 0x8b, 8, 0, 0, 0, 0, 0, 0, (byte) 0xff });
    }
    public GZIPOutputStream(OutputStream out, int size) throws IOException { this(out, size, false); }
    public GZIPOutputStream(OutputStream out, boolean syncFlush) throws IOException { this(out, 512, syncFlush); }
    public GZIPOutputStream(OutputStream out) throws IOException { this(out, 512, false); }

    public synchronized void write(byte[] b, int off, int len) throws IOException {
        super.write(b, off, len);
        crc.update(b, off, len);
    }
    public void finish() throws IOException {
        if (trailerDone) return;
        super.finish();
        long c = crc.getValue(), n = def.getBytesRead();
        out.write(new byte[] { (byte) c, (byte) (c >> 8), (byte) (c >> 16), (byte) (c >> 24),
                               (byte) n, (byte) (n >> 8), (byte) (n >> 16), (byte) (n >> 24) });
        trailerDone = true;
    }
    public void close() throws IOException {
        try { finish(); } finally { def.end(); out.close(); }
    }
}
