/* jvmrecomp classlib -- our own java.io.RandomAccessFile (MIT), on stdio
 * (runtime/src/fileio.c). ponytail: no getChannel(); readLine is Latin-1. */
package java.io;

public class RandomAccessFile implements Closeable {
    private long handle;
    public RandomAccessFile(String name, String mode) throws FileNotFoundException {
        handle = open0(name, mode.contains("w"));
        if (handle == 0) throw new FileNotFoundException(name);
    }
    public RandomAccessFile(File f, String mode) throws FileNotFoundException { this(f.getPath(), mode); }
    public int read() throws IOException { return read0(handle); }
    public int read(byte[] b, int off, int len) throws IOException { return len == 0 ? 0 : readBytes0(handle, b, off, len); }
    public int read(byte[] b) throws IOException { return read(b, 0, b.length); }
    public void write(byte[] b, int off, int len) throws IOException { writeBytes0(handle, b, off, len); }
    public void write(byte[] b) throws IOException { write(b, 0, b.length); }
    public void seek(long pos) throws IOException { seek0(handle, pos); }
    public long getFilePointer() throws IOException { return tell0(handle); }
    public long length() throws IOException { return length0(handle); }
    public String readLine() throws IOException {
        StringBuilder sb = new StringBuilder();
        int c = read();
        if (c < 0) return null;
        while (c >= 0 && c != 10) {
            if (c != 13) sb.append((char) c);
            c = read();
        }
        return sb.toString();
    }
    public void close() throws IOException { if (handle != 0) { close0(handle); handle = 0; } }

    private static native long open0(String name, boolean write);
    private static native int read0(long h);
    private static native int readBytes0(long h, byte[] b, int off, int len);
    private static native void writeBytes0(long h, byte[] b, int off, int len);
    private static native void seek0(long h, long pos);
    private static native long tell0(long h);
    private static native long length0(long h);
    private static native void close0(long h);
}
