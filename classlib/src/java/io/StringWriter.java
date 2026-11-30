/* jvmrecomp classlib -- our own java.io.StringWriter (MIT). */
package java.io;

public class StringWriter extends Writer {
    private final StringBuffer buf = new StringBuffer();
    public StringWriter() {}
    public StringWriter(int size) { if (size < 0) throw new IllegalArgumentException("Negative buffer size"); }
    public void write(char[] b, int off, int len) { for (int i = 0; i < len; i++) buf.append(b[off + i]); }
    public void write(int c) { buf.append((char) c); }
    public void write(String s) { buf.append(s); }
    public StringBuffer getBuffer() { return buf; }
    public String toString() { return buf.toString(); }
}
