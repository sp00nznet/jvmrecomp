/* jvmrecomp classlib -- our own java.io.Reader (MIT). */
package java.io;

public abstract class Reader implements Closeable {
    protected Reader() {}
    public abstract int read(char[] buf, int off, int len) throws IOException;
    public int read() throws IOException {
        char[] c = new char[1];
        return read(c, 0, 1) <= 0 ? -1 : c[0];
    }
    public int read(char[] buf) throws IOException { return read(buf, 0, buf.length); }
    public void close() throws IOException {}
}
