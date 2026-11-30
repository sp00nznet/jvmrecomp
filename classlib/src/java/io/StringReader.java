/* jvmrecomp classlib -- our own java.io.StringReader (MIT). */
package java.io;

public class StringReader extends Reader {
    private String s;
    private int pos, mark;
    public StringReader(String s) { this.s = s; }
    private void open() throws IOException { if (s == null) throw new IOException("Stream closed"); }
    public int read() throws IOException { open(); return pos < s.length() ? s.charAt(pos++) : -1; }
    public int read(char[] buf, int off, int len) throws IOException {
        open();
        if (len == 0) return 0;
        if (pos >= s.length()) return -1;
        int n = Math.min(len, s.length() - pos);
        s.getChars(pos, pos + n, buf, off);
        pos += n;
        return n;
    }
    public long skip(long n) throws IOException {
        open();
        long k = Math.max(-pos, Math.min(n, s.length() - pos));
        pos += (int) k;
        return k;
    }
    public boolean ready() throws IOException { open(); return true; }
    public boolean markSupported() { return true; }
    public void mark(int limit) throws IOException { open(); mark = pos; }
    public void reset() throws IOException { open(); pos = mark; }
    public void close() { s = null; }
}
