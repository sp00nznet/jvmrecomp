/* jvmrecomp classlib -- our own java.io.Writer (MIT). */
package java.io;

public abstract class Writer implements Closeable {
    protected Writer() {}
    public abstract void write(char[] buf, int off, int len) throws IOException;
    public void write(int c) throws IOException { write(new char[] { (char) c }, 0, 1); }
    public void write(String s) throws IOException { write(s.toCharArray(), 0, s.length()); }
    public Writer append(CharSequence s) throws IOException { write(String.valueOf(s)); return this; }
    public void flush() throws IOException {}
    public void close() throws IOException {}
}
