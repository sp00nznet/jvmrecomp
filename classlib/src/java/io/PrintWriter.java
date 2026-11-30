/* jvmrecomp classlib -- our own java.io.PrintWriter (MIT). */
package java.io;

public class PrintWriter extends Writer {
    protected Writer out;
    public PrintWriter(Writer out) { this.out = out; }
    public PrintWriter(Writer out, boolean autoFlush) { this.out = out; }
    public PrintWriter(OutputStream out) { this(new BufferedWriter(new OutputStreamWriter(out))); }
    public PrintWriter(OutputStream out, boolean autoFlush) { this(new BufferedWriter(new OutputStreamWriter(out))); }
    public void write(char[] b, int off, int len) {
        try { out.write(b, off, len); } catch (IOException e) { }
    }
    public void print(String s) { write(String.valueOf(s)); }
    public void print(Object o) { write(String.valueOf(o)); }
    public void println(String s) { print(s); write("\n"); }
    public void println(Object o) { print(o); write("\n"); }
    public void println() { write("\n"); }
    public void print(int v) { print(String.valueOf(v)); }
    public void print(long v) { print(String.valueOf(v)); }
    public void print(char v) { print(String.valueOf(v)); }
    public void print(boolean v) { print(String.valueOf(v)); }
    public void print(double v) { print(String.valueOf(v)); }
    public void println(int v) { println(String.valueOf(v)); }
    public void println(long v) { println(String.valueOf(v)); }
    public void println(char v) { println(String.valueOf(v)); }
    public void println(boolean v) { println(String.valueOf(v)); }
    public void println(double v) { println(String.valueOf(v)); }
    public void write(String s) { char[] c = s.toCharArray(); write(c, 0, c.length); }
    public void flush() { try { out.flush(); } catch (IOException e) { } }
    public void close() { try { out.close(); } catch (IOException e) { } }
}
