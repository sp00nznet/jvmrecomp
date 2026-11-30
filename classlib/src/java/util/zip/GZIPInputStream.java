/* jvmrecomp classlib -- our own java.util.zip.GZIPInputStream (MIT): RFC 1952,
 * one member. ponytail: concatenated members after the first are not read. */
package java.util.zip;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

public class GZIPInputStream extends InflaterInputStream {
    protected CRC32 crc = new CRC32();
    protected boolean eos;

    public GZIPInputStream(InputStream in, int size) throws IOException {
        super(in, new Inflater(true), size);
        readHeader();
    }
    public GZIPInputStream(InputStream in) throws IOException { this(in, 512); }

    private int u8() throws IOException { int b = in.read(); if (b < 0) throw new EOFException(); return b; }
    private int u16() throws IOException { return u8() | (u8() << 8); }
    private void readHeader() throws IOException {
        if (u16() != 0x8b1f) throw new ZipException("Not in GZIP format");
        if (u8() != 8) throw new ZipException("Unsupported compression method");
        int flg = u8();
        for (int i = 0; i < 6; i++) u8();
        if ((flg & 4) != 0) { int n = u16(); while (n-- > 0) u8(); }
        if ((flg & 8) != 0) while (u8() != 0) { }
        if ((flg & 16) != 0) while (u8() != 0) { }
        if ((flg & 2) != 0) u16();
    }
    public int read(byte[] b, int off, int n) throws IOException {
        if (eos) return -1;
        int k = super.read(b, off, n);
        if (k == -1) { eos = true; return -1; }
        crc.update(b, off, k);
        return k;
    }
    public void close() throws IOException { inf.end(); super.close(); }
}
