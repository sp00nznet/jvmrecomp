/* jvmrecomp classlib -- our own java.io.PrintWriter (MIT). */
package java.io;

public class PrintWriter extends Writer {
    protected Writer out;
    public PrintWriter(Writer out) { this.out = out; }
    public PrintWriter(Writer out, boolean autoFlush) { this.out = out; }
    public void write(char[] b, int off, int len) {
        try { out.write(b, off, len); } catch (IOException e) { }
    }
    public void print(String s) { write(String.valueOf(s)); }
    public void print(Object o) { write(String.valueOf(o)); }
    public void println(String s) { print(s); write("\n"); }
    public void println(Object o) { print(o); write("\n"); }
    public void println() { write("\n"); }
    public void write(String s) { char[] c = s.toCharArray(); write(c, 0, c.length); }
    public void flush() { try { out.flush(); } catch (IOException e) { } }
    public void close() { try { out.close(); } catch (IOException e) { } }
}
