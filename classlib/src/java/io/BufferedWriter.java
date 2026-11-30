/* jvmrecomp classlib -- our own java.io.BufferedWriter (MIT). */
package java.io;

public class BufferedWriter extends Writer {
    private Writer out;
    private char[] cb;
    private int n;
    public BufferedWriter(Writer out) { this(out, 8192); }
    public BufferedWriter(Writer out, int size) {
        if (size <= 0) throw new IllegalArgumentException("Buffer size <= 0");
        this.out = out;
        cb = new char[size];
    }
    private void open() throws IOException { if (out == null) throw new IOException("Stream closed"); }
    private void flushBuffer() throws IOException { open(); if (n > 0) { out.write(cb, 0, n); n = 0; } }
    public synchronized void write(int c) throws IOException {
        open();
        if (n >= cb.length) flushBuffer();
        cb[n++] = (char) c;
    }
    public synchronized void write(char[] b, int off, int len) throws IOException {
        open();
        if (len >= cb.length) { flushBuffer(); out.write(b, off, len); return; }
        while (len > 0) {
            int k = Math.min(cb.length - n, len);
            System.arraycopy(b, off, cb, n, k);
            n += k; off += k; len -= k;
            if (n >= cb.length) flushBuffer();
        }
    }
    public synchronized void write(String s, int off, int len) throws IOException {
        open();
        while (len > 0) {
            int k = Math.min(cb.length - n, len);
            s.getChars(off, off + k, cb, n);
            n += k; off += k; len -= k;
            if (n >= cb.length) flushBuffer();
        }
    }
    public void write(String s) throws IOException { write(s, 0, s.length()); }
    public void newLine() throws IOException { write(System.lineSeparator()); }
    public synchronized void flush() throws IOException { flushBuffer(); out.flush(); }
    public synchronized void close() throws IOException {
        if (out == null) return;
        try { flushBuffer(); } finally { out.close(); out = null; cb = null; }
    }
}
