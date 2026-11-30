/* jvmrecomp classlib -- our own java.io.ByteArrayOutputStream (MIT). */
package java.io;

public class ByteArrayOutputStream extends OutputStream {
    protected byte[] buf;
    protected int count;
    public ByteArrayOutputStream() { buf = new byte[32]; }
    public ByteArrayOutputStream(int n) { buf = new byte[Math.max(n, 1)]; }
    private void ensure(int n) {
        if (n > buf.length) {
            byte[] b = new byte[Math.max(n, buf.length * 2)];
            System.arraycopy(buf, 0, b, 0, count);
            buf = b;
        }
    }
    public void write(int b) { ensure(count + 1); buf[count++] = (byte) b; }
    public void write(byte[] b, int off, int len) { ensure(count + len); System.arraycopy(b, off, buf, count, len); count += len; }
    public byte[] toByteArray() { byte[] b = new byte[count]; System.arraycopy(buf, 0, b, 0, count); return b; }
    public int size() { return count; }
    public void reset() { count = 0; }
    public String toString() { return new String(buf, 0, count, java.nio.charset.StandardCharsets.UTF_8); }
}
