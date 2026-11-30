/* jvmrecomp classlib -- our own java.io.DataInputStream (MIT). */
package java.io;

public class DataInputStream extends FilterInputStream {
    public DataInputStream(InputStream in) { super(in); }
    private int b() throws IOException { int c = in.read(); if (c < 0) throw new EOFException(); return c; }
    public final void readFully(byte[] buf) throws IOException { readFully(buf, 0, buf.length); }
    public final void readFully(byte[] buf, int off, int len) throws IOException {
        for (int n = 0; n < len; ) {
            int k = in.read(buf, off + n, len - n);
            if (k < 0) throw new EOFException();
            n += k;
        }
    }
    public final boolean readBoolean() throws IOException { return b() != 0; }
    public final byte readByte() throws IOException { return (byte) b(); }
    public final int readUnsignedByte() throws IOException { return b(); }
    public final short readShort() throws IOException { return (short) ((b() << 8) | b()); }
    public final int readUnsignedShort() throws IOException { return (b() << 8) | b(); }
    public final char readChar() throws IOException { return (char) ((b() << 8) | b()); }
    public final int readInt() throws IOException { return (b() << 24) | (b() << 16) | (b() << 8) | b(); }
    public final long readLong() throws IOException { return ((long) readInt() << 32) | (readInt() & 0xffffffffL); }
    public final float readFloat() throws IOException { return Float.intBitsToFloat(readInt()); }
    public final double readDouble() throws IOException { return Double.longBitsToDouble(readLong()); }
    public final String readUTF() throws IOException {
        int n = readUnsignedShort();
        byte[] u = new byte[n];
        readFully(u);
        return new String(u, 0, n, "UTF-8");
    }
}
