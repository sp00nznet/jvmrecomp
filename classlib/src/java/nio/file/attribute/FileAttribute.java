/* jvmrecomp classlib -- our own java.nio.file.attribute.FileAttribute (MIT). */
package java.nio.file.attribute;

public interface FileAttribute<T> {
    String name();
    T value();
}
