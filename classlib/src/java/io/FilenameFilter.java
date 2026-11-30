/* jvmrecomp classlib -- our own java.io.FilenameFilter (MIT). */
package java.io;

public interface FilenameFilter {
    boolean accept(File dir, String name);
}
