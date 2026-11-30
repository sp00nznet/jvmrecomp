/* jvmrecomp classlib -- our own java.io.FileWriter (MIT): UTF-8 text to a
 * FileOutputStream. */
package java.io;

public class FileWriter extends Writer {
    private final FileOutputStream out;
    public FileWriter(String name) throws IOException { this(name, false); }
    public FileWriter(String name, boolean append) throws IOException { out = new FileOutputStream(name, append); }
    public FileWriter(File f) throws IOException { this(f.getPath(), false); }
    public FileWriter(File f, boolean append) throws IOException { this(f.getPath(), append); }
    public void write(char[] buf, int off, int len) throws IOException {
        byte[] b = new String(buf, off, len).getBytes("UTF-8");
        out.write(b, 0, b.length);
    }
    public void flush() throws IOException { out.flush(); }
    public void close() throws IOException { out.close(); }
}
