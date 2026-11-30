/* jvmrecomp classlib -- our own java.io.CharArrayWriter (MIT). */
package java.io;

public class CharArrayWriter extends Writer {
    protected char[] buf;
    protected int count;
    public CharArrayWriter() { this(32); }
    public CharArrayWriter(int size) {
        if (size < 0) throw new IllegalArgumentException("Negative initial size: " + size);
        buf = new char[size];
    }
    private void grow(int need) {
        if (need > buf.length) buf = java.util.Arrays.copyOf(buf, Math.max(buf.length << 1, need));
    }
    public synchronized void write(int c) { grow(count + 1); buf[count++] = (char) c; }
    public synchronized void write(char[] c, int off, int len) {
        grow(count + len);
        System.arraycopy(c, off, buf, count, len);
        count += len;
    }
    public synchronized void write(String s) { int len = s.length(); grow(count + len); s.getChars(0, len, buf, count); count += len; }
    public CharArrayWriter append(CharSequence s) { write(String.valueOf(s)); return this; }
    public synchronized void writeTo(Writer out) throws IOException { out.write(buf, 0, count); }
    public synchronized void reset() { count = 0; }
    public synchronized char[] toCharArray() { return java.util.Arrays.copyOf(buf, count); }
    public synchronized int size() { return count; }
    public synchronized String toString() { return new String(buf, 0, count); }
}
