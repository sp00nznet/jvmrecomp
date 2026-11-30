/* jvmrecomp classlib -- our own java.util.stream.BaseStream (MIT). */
package java.util.stream;

public interface BaseStream<T, S extends BaseStream<T, S>> extends AutoCloseable {
    java.util.Iterator<T> iterator();
    void close();
}
