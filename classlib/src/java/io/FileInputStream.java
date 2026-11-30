/* jvmrecomp classlib -- our own java.io.FileInputStream (MIT). */
package java.io;

public class FileInputStream extends InputStream {
    private long handle;
    public FileInputStream(String name) throws FileNotFoundException {
        handle = open0(name);
        if (handle == 0) throw new FileNotFoundException(name + " (No such file or directory)");
    }
    public FileInputStream(File f) throws FileNotFoundException { this(f.getPath()); }
    public int read() throws IOException { return read0(handle); }
    public int read(byte[] b, int off, int len) throws IOException {
        if (len == 0) return 0;
        return readBytes0(handle, b, off, len);
    }
    public void close() throws IOException { if (handle != 0) { close0(handle); handle = 0; } }

    private static native long open0(String name);
    private static native int read0(long h);
    private static native int readBytes0(long h, byte[] b, int off, int len);
    private static native void close0(long h);
}
