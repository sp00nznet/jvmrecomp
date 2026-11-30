/* jvmrecomp classlib -- our own java.io.BufferedReader (MIT). */
package java.io;

public class BufferedReader extends Reader {
    private final Reader in;
    private int peek = -2;
    public BufferedReader(Reader in) { this.in = in; }
    public BufferedReader(Reader in, int size) { this.in = in; }
    public int read() throws IOException {
        if (peek != -2) { int p = peek; peek = -2; return p; }
        return in.read();
    }
    public int read(char[] buf, int off, int len) throws IOException {
        int n = 0;
        while (n < len) { int c = read(); if (c < 0) break; buf[off + n++] = (char) c; }
        return n == 0 && len > 0 ? -1 : n;
    }
    public String readLine() throws IOException {
        StringBuilder sb = new StringBuilder();
        int c = read();
        if (c < 0) return null;
        while (c >= 0 && c != '\n' && c != '\r') { sb.append((char) c); c = read(); }
        if (c == '\r') { int d = read(); if (d != '\n') peek = d; }
        return sb.toString();
    }
    public void close() throws IOException { in.close(); }
}
