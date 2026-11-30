/* jvmrecomp classlib -- our own java.nio.file.FileSystem (MIT): the default one only. */
package java.nio.file;

public class FileSystem implements java.io.Closeable {
    FileSystem() {}
    public Path getPath(String first, String... more) { return Path.of(first, more); }
    public String getSeparator() { return "/"; }
    public boolean isOpen() { return true; }
    public void close() {}
}
