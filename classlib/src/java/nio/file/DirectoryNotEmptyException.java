/* jvmrecomp classlib -- our own java.nio.file.DirectoryNotEmptyException (MIT). */
package java.nio.file;

public class DirectoryNotEmptyException extends FileSystemException {
    public DirectoryNotEmptyException(String dir) { super(dir); }
}
