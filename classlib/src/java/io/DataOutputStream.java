/* jvmrecomp classlib -- our own java.io.DataOutputStream (MIT). */
package java.io;

public class DataOutputStream extends FilterOutputStream {
    protected int written;
    public DataOutputStream(OutputStream out) { super(out); }
    public void write(int b) throws IOException { out.write(b); written++; }
    public void write(byte[] b, int off, int len) throws IOException { out.write(b, off, len); written += len; }
    public final void writeBoolean(boolean v) throws IOException { write(v ? 1 : 0); }
    public final void writeByte(int v) throws IOException { write(v); }
    public final void writeShort(int v) throws IOException { write(v >>> 8); write(v); }
    public final void writeChar(int v) throws IOException { write(v >>> 8); write(v); }
    public final void writeInt(int v) throws IOException { write(v >>> 24); write(v >>> 16); write(v >>> 8); write(v); }
    public final void writeLong(long v) throws IOException { writeInt((int) (v >>> 32)); writeInt((int) v); }
    public final void writeFloat(float v) throws IOException { writeInt(Float.floatToIntBits(v)); }
    public final void writeDouble(double v) throws IOException { writeLong(Double.doubleToLongBits(v)); }
    public final void writeUTF(String s) throws IOException {
        byte[] u = s.getBytes();
        writeShort(u.length);
        write(u, 0, u.length);
    }
    public final int size() { return written; }
}
