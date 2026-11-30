/* jvmrecomp classlib -- our own java.io.FileFilter (MIT). */
package java.io;

public interface FileFilter {
    boolean accept(File f);
}
