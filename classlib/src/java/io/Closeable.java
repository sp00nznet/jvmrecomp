/* jvmrecomp classlib -- our own java.io.Closeable (MIT). */
package java.io;

public interface Closeable extends AutoCloseable {
    void close() throws IOException;
}
