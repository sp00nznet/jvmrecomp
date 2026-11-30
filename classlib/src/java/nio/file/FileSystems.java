/* jvmrecomp classlib -- our own java.nio.file.FileSystems (MIT).
 * ponytail: only the default file system (no zip file systems). */
package java.nio.file;

public final class FileSystems {
    private static final FileSystem DEFAULT = new FileSystem();
    private FileSystems() {}
    public static FileSystem getDefault() { return DEFAULT; }
}
