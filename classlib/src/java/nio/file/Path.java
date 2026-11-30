/* jvmrecomp classlib -- our own java.nio.file.Path (MIT): '/'-separated
 * paths on the default file system (PathImpl). */
package java.nio.file;

import java.io.File;

public interface Path extends Comparable<Path>, Iterable<Path> {
    static Path of(String first, String... more) { return PathImpl.of(first, more); }
    static Path of(java.net.URI uri) {
        String p = uri.getPath();
        if (p.length() > 2 && p.charAt(0) == '/' && p.charAt(2) == ':') p = p.substring(1);   /* /C:/x */
        return PathImpl.of(p);
    }
    boolean isAbsolute();
    Path getRoot();
    Path getFileName();
    Path getParent();
    int getNameCount();
    Path getName(int index);
    Path subpath(int begin, int end);
    boolean startsWith(Path other);
    boolean endsWith(Path other);
    Path normalize();
    Path resolve(Path other);
    Path relativize(Path other);
    Path toAbsolutePath();
    Path toRealPath(LinkOption... options);
    File toFile();
    FileSystem getFileSystem();
    default boolean startsWith(String other) { return startsWith(of(other)); }
    default boolean endsWith(String other) { return endsWith(of(other)); }
    default Path resolve(String other) { return resolve(of(other)); }
    default Path resolve(String first, String... more) {
        Path p = resolve(first);
        for (String m : more) p = p.resolve(m);
        return p;
    }
    default Path resolveSibling(String other) {
        Path parent = getParent();
        return parent == null ? of(other) : parent.resolve(other);
    }
}
