/* jvmrecomp classlib -- our own java.io.FileOutputStream (MIT), on the C
 * runtime's stdio (runtime/src/fileio.c). ponytail: no getChannel(). */
package java.io;

public class FileOutputStream extends OutputStream {
    private long handle;
    public FileOutputStream(String name) throws FileNotFoundException { this(name, false); }
    public FileOutputStream(String name, boolean append) throws FileNotFoundException {
        if (name == null) throw new NullPointerException();
        handle = open0(name, append);
        if (handle == 0) throw new FileNotFoundException(name + " (cannot open for writing)");
    }
    public FileOutputStream(File f) throws FileNotFoundException { this(f.getPath(), false); }
    public FileOutputStream(File f, boolean append) throws FileNotFoundException { this(f.getPath(), append); }
    public void write(int b) throws IOException {
        if (handle == 0) throw new IOException("Stream Closed");
        write0(handle, b);
    }
    public void write(byte[] b, int off, int len) throws IOException {
        if (handle == 0) throw new IOException("Stream Closed");
        if (off < 0 || len < 0 || off + len > b.length) throw new IndexOutOfBoundsException();
        writeBytes0(handle, b, off, len);
    }
    public void flush() throws IOException { if (handle != 0) flush0(handle); }
    public void close() throws IOException { if (handle != 0) { close0(handle); handle = 0; } }

    private static native long open0(String name, boolean append);
    private static native void write0(long h, int b);
    private static native void writeBytes0(long h, byte[] b, int off, int len);
    private static native void flush0(long h);
    private static native void close0(long h);
}
