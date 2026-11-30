/* jvmrecomp classlib -- our own java.nio.file.DirectoryStream (MIT). */
package java.nio.file;

import java.io.Closeable;
import java.io.IOException;

public interface DirectoryStream<T> extends Closeable, Iterable<T> {
    interface Filter<T> { boolean accept(T entry) throws IOException; }
}
