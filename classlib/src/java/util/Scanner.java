/* jvmrecomp classlib -- our own java.util.Scanner (MIT): tokens split by a
 * delimiter pattern (whitespace by default) and lines.
 * ponytail: reads the whole source into memory first; no locale-aware
 * number parsing, no findInLine/skip. */
package java.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Scanner implements Iterator<String>, java.io.Closeable {
    private String text;
    private int pos;
    private Pattern delim = Pattern.compile("\\s+");
    private Readable source;
    private boolean closed;

    public Scanner(Readable source) { this.source = source; }
    public Scanner(InputStream in) { this(new InputStreamReader(in)); }
    public Scanner(InputStream in, String charset) { this(new InputStreamReader(in)); }
    public Scanner(String s) { text = s; }
    public Scanner(java.io.File f) throws java.io.FileNotFoundException { this(new java.io.FileReader(f)); }

    private String text() {
        if (closed) throw new IllegalStateException("Scanner closed");
        if (text == null) {
            StringBuilder sb = new StringBuilder();
            java.nio.CharBuffer cb = java.nio.CharBuffer.allocate(8192);
            try {
                while (source.read(cb) >= 0) {
                    cb.flip();
                    sb.append(cb);
                    cb.clear();
                }
            } catch (IOException e) { }
            text = sb.toString();
        }
        return text;
    }

    public Scanner useDelimiter(String pattern) { delim = Pattern.compile(pattern); return this; }
    public Scanner useDelimiter(Pattern pattern) { delim = pattern; return this; }
    public Pattern delimiter() { return delim; }

    /* the next token's [start, end), or null */
    private int[] token() {
        String t = text();
        int s = pos;
        Matcher m = delim.matcher(t);
        if (m.find(s) && m.start() == s) s = m.end();
        if (s >= t.length()) return null;
        int e = m.find(s) ? m.start() : t.length();
        while (e == s && e < t.length()) {     /* an empty match: look further */
            if (!m.find(e + 1)) { e = t.length(); break; }
            e = m.start();
        }
        return new int[] { s, e };
    }
    public boolean hasNext() { return token() != null; }
    public String next() {
        int[] k = token();
        if (k == null) throw new NoSuchElementException();
        pos = k[1];
        return text.substring(k[0], k[1]);
    }
    public boolean hasNextInt() {
        int[] k = token();
        if (k == null) return false;
        try { Integer.parseInt(text.substring(k[0], k[1])); return true; } catch (NumberFormatException e) { return false; }
    }
    public int nextInt() {
        int[] k = token();
        if (k == null) throw new NoSuchElementException();
        String s = text.substring(k[0], k[1]);
        int v;
        try { v = Integer.parseInt(s); } catch (NumberFormatException e) { throw new InputMismatchException("For input string: \"" + s + "\""); }
        pos = k[1];
        return v;
    }
    public long nextLong() { return Long.parseLong(next()); }
    public double nextDouble() { return Double.parseDouble(next()); }
    public boolean hasNextLine() { return pos < text().length(); }
    public String nextLine() {
        String t = text();
        if (pos >= t.length()) throw new NoSuchElementException("No line found");
        int e = pos;
        while (e < t.length() && t.charAt(e) != '\n' && t.charAt(e) != '\r') e++;
        String line = t.substring(pos, e);
        if (e < t.length()) e += t.charAt(e) == '\r' && e + 1 < t.length() && t.charAt(e + 1) == '\n' ? 2 : 1;
        pos = e;
        return line;
    }
    public void close() {
        if (closed) return;
        closed = true;
        if (source instanceof java.io.Closeable c) { try { c.close(); } catch (IOException e) { } }
    }
}
