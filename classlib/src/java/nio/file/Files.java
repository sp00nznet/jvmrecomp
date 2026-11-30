/* jvmrecomp classlib -- our own java.nio.file.Files (MIT), over java.io.File
 * and the file streams. ponytail: no symbolic links, permissions or
 * attribute views beyond the basic ones; the Stream-returning methods
 * (lines/list/walk are eager). */
package java.nio.file;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Files {
    private Files() {}

    private static File f(Path p) { return p.toFile(); }
    private static boolean has(Object[] opts, Object o) {
        if (opts != null) for (Object x : opts) if (x == o) return true;
        return false;
    }

    public static boolean exists(Path p, LinkOption... o) { return f(p).exists(); }
    public static boolean notExists(Path p, LinkOption... o) { return !f(p).exists(); }
    public static boolean isDirectory(Path p, LinkOption... o) { return f(p).isDirectory(); }
    public static boolean isRegularFile(Path p, LinkOption... o) { return f(p).isFile(); }
    public static boolean isReadable(Path p) { return f(p).canRead(); }
    public static boolean isWritable(Path p) { return f(p).canWrite(); }
    public static boolean isSymbolicLink(Path p) { return false; }
    public static boolean isHidden(Path p) { Path n = p.getFileName(); return n != null && n.toString().startsWith("."); }
    public static boolean isSameFile(Path a, Path b) throws IOException {
        return a.equals(b) || a.toAbsolutePath().normalize().equals(b.toAbsolutePath().normalize());
    }
    public static long size(Path p) throws IOException {
        if (!f(p).exists()) throw new NoSuchFileException(p.toString());
        return f(p).length();
    }
    public static FileTime getLastModifiedTime(Path p, LinkOption... o) throws IOException {
        if (!f(p).exists()) throw new NoSuchFileException(p.toString());
        return FileTime.fromMillis(f(p).lastModified());
    }

    public static Path createDirectory(Path p, FileAttribute<?>... a) throws IOException {
        if (f(p).exists()) throw new FileAlreadyExistsException(p.toString());
        if (!f(p).mkdir()) throw new IOException("cannot create directory " + p);
        return p;
    }
    public static Path createDirectories(Path p, FileAttribute<?>... a) throws IOException {
        File d = f(p);
        if (d.isDirectory()) return p;
        if (d.exists()) throw new FileAlreadyExistsException(p.toString());
        if (!d.mkdirs() && !d.isDirectory()) throw new IOException("cannot create directories " + p);
        return p;
    }
    public static Path createFile(Path p, FileAttribute<?>... a) throws IOException {
        if (!f(p).createNewFile()) throw new FileAlreadyExistsException(p.toString());
        return p;
    }
    private static int tmpCounter;
    private static synchronized String tmpName(String prefix, String suffix) {
        return (prefix == null ? "" : prefix) + System.nanoTime() + "-" + (tmpCounter++) + (suffix == null ? ".tmp" : suffix);
    }
    private static Path tmpDir() { return Path.of(System.getProperty("java.io.tmpdir")); }
    public static Path createTempFile(Path dir, String prefix, String suffix, FileAttribute<?>... a) throws IOException {
        return createFile(dir.resolve(tmpName(prefix, suffix)));
    }
    public static Path createTempFile(String prefix, String suffix, FileAttribute<?>... a) throws IOException {
        return createTempFile(tmpDir(), prefix, suffix);
    }
    public static Path createTempDirectory(Path dir, String prefix, FileAttribute<?>... a) throws IOException {
        return createDirectory(dir.resolve(tmpName(prefix, "")));
    }
    public static Path createTempDirectory(String prefix, FileAttribute<?>... a) throws IOException {
        return createTempDirectory(tmpDir(), prefix);
    }

    public static void delete(Path p) throws IOException {
        File d = f(p);
        if (!d.exists()) throw new NoSuchFileException(p.toString());
        if (d.isDirectory()) { String[] l = d.list(); if (l != null && l.length > 0) throw new DirectoryNotEmptyException(p.toString()); }
        if (!d.delete()) throw new IOException("cannot delete " + p);
    }
    public static boolean deleteIfExists(Path p) throws IOException {
        if (!f(p).exists()) return false;
        delete(p);
        return true;
    }
    public static Path move(Path src, Path dst, CopyOption... o) throws IOException {
        if (!f(src).exists()) throw new NoSuchFileException(src.toString());
        if (f(dst).exists() && !has(o, StandardCopyOption.REPLACE_EXISTING)) throw new FileAlreadyExistsException(dst.toString());
        if (!f(src).renameTo(f(dst))) {
            copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
            delete(src);
        }
        return dst;
    }
    public static Path copy(Path src, Path dst, CopyOption... o) throws IOException {
        if (!f(src).exists()) throw new NoSuchFileException(src.toString());
        if (f(dst).exists() && !has(o, StandardCopyOption.REPLACE_EXISTING)) throw new FileAlreadyExistsException(dst.toString());
        if (f(src).isDirectory()) { f(dst).mkdir(); return dst; }
        write(dst, readAllBytes(src));
        return dst;
    }
    public static long copy(InputStream in, Path dst, CopyOption... o) throws IOException {
        if (f(dst).exists() && !has(o, StandardCopyOption.REPLACE_EXISTING)) throw new FileAlreadyExistsException(dst.toString());
        long n = 0;
        try (OutputStream out = new FileOutputStream(f(dst))) {
            byte[] b = new byte[65536];
            int r;
            while ((r = in.read(b, 0, b.length)) > 0) { out.write(b, 0, r); n += r; }
        }
        return n;
    }

    public static InputStream newInputStream(Path p, OpenOption... o) throws IOException {
        if (!f(p).isFile()) throw new NoSuchFileException(p.toString());
        return new FileInputStream(f(p));
    }
    public static OutputStream newOutputStream(Path p, OpenOption... o) throws IOException {
        if (has(o, StandardOpenOption.CREATE_NEW) && f(p).exists()) throw new FileAlreadyExistsException(p.toString());
        return new FileOutputStream(f(p), has(o, StandardOpenOption.APPEND));
    }
    public static BufferedReader newBufferedReader(Path p) throws IOException {
        return new BufferedReader(new InputStreamReader(newInputStream(p)));
    }
    public static BufferedReader newBufferedReader(Path p, Charset cs) throws IOException { return newBufferedReader(p); }

    public static byte[] readAllBytes(Path p) throws IOException {
        try (InputStream in = newInputStream(p)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[65536];
            int r;
            while ((r = in.read(b, 0, b.length)) > 0) out.write(b, 0, r);
            return out.toByteArray();
        }
    }
    public static String readString(Path p) throws IOException { return new String(readAllBytes(p), "UTF-8"); }
    public static String readString(Path p, Charset cs) throws IOException { return readString(p); }
    public static List<String> readAllLines(Path p) throws IOException {
        List<String> l = new ArrayList<>();
        try (BufferedReader r = newBufferedReader(p)) {
            String s;
            while ((s = r.readLine()) != null) l.add(s);
        }
        return l;
    }
    public static List<String> readAllLines(Path p, Charset cs) throws IOException { return readAllLines(p); }
    public static Path write(Path p, byte[] bytes, OpenOption... o) throws IOException {
        try (OutputStream out = newOutputStream(p, o)) { out.write(bytes, 0, bytes.length); }
        return p;
    }
    public static Path writeString(Path p, CharSequence s, OpenOption... o) throws IOException {
        return write(p, s.toString().getBytes("UTF-8"), o);
    }
    public static Path write(Path p, Iterable<? extends CharSequence> lines, OpenOption... o) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (CharSequence l : lines) sb.append(l).append('\n');
        return writeString(p, sb, o);
    }

    public static DirectoryStream<Path> newDirectoryStream(Path dir) throws IOException {
        return newDirectoryStream(dir, (DirectoryStream.Filter<Path>) null);
    }
    public static DirectoryStream<Path> newDirectoryStream(Path dir, DirectoryStream.Filter<? super Path> filter) throws IOException {
        String[] names = f(dir).list();
        if (names == null) throw new NoSuchFileException(dir.toString());
        List<Path> l = new ArrayList<>();
        for (String n : names) {
            Path c = dir.resolve(n);
            if (filter == null || filter.accept(c)) l.add(c);
        }
        return new DirectoryStream<Path>() {
            public Iterator<Path> iterator() { return l.iterator(); }
            public void close() {}
        };
    }

    public static java.util.stream.Stream<Path> list(Path dir) throws IOException {
        List<Path> l = new ArrayList<>();
        for (Path p : newDirectoryStream(dir)) l.add(p);
        return java.util.stream.StreamImpl.of(l);
    }
    public static java.util.stream.Stream<String> lines(Path p) throws IOException { return java.util.stream.StreamImpl.of(readAllLines(p)); }
    public static java.util.stream.Stream<String> lines(Path p, Charset cs) throws IOException { return lines(p); }
    public static java.util.stream.Stream<Path> walk(Path start, FileVisitOption... o) throws IOException {
        return walk(start, Integer.MAX_VALUE, o);
    }
    public static java.util.stream.Stream<Path> walk(Path start, int depth, FileVisitOption... o) throws IOException {
        List<Path> l = new ArrayList<>();
        collect(start, depth, l);
        return java.util.stream.StreamImpl.of(l);
    }
    private static void collect(Path p, int depth, List<Path> out) throws IOException {
        if (!f(p).exists()) throw new NoSuchFileException(p.toString());
        out.add(p);
        if (depth <= 0 || !f(p).isDirectory()) return;
        String[] names = f(p).list();
        if (names != null) for (String n : names) collect(p.resolve(n), depth - 1, out);
    }

    @SuppressWarnings("unchecked")
    public static <A extends BasicFileAttributes> A readAttributes(Path p, Class<A> type, LinkOption... o) throws IOException {
        File d = f(p);
        if (!d.exists()) throw new NoSuchFileException(p.toString());
        final long mtime = d.lastModified(), size = d.length();
        final boolean dir = d.isDirectory();
        return (A) new BasicFileAttributes() {
            public FileTime lastModifiedTime() { return FileTime.fromMillis(mtime); }
            public FileTime lastAccessTime() { return FileTime.fromMillis(mtime); }
            public FileTime creationTime() { return FileTime.fromMillis(mtime); }
            public boolean isRegularFile() { return !dir; }
            public boolean isDirectory() { return dir; }
            public boolean isSymbolicLink() { return false; }
            public boolean isOther() { return false; }
            public long size() { return size; }
            public Object fileKey() { return null; }
        };
    }

    public static Path walkFileTree(Path start, FileVisitor<? super Path> v) throws IOException {
        walk(start, v);
        return start;
    }
    private static FileVisitResult walk(Path p, FileVisitor<? super Path> v) throws IOException {
        BasicFileAttributes a;
        try { a = readAttributes(p, BasicFileAttributes.class); }
        catch (IOException e) { return v.visitFileFailed(p, e); }
        if (!a.isDirectory()) return v.visitFile(p, a);
        FileVisitResult r = v.preVisitDirectory(p, a);
        if (r != FileVisitResult.CONTINUE) return r == FileVisitResult.SKIP_SUBTREE ? FileVisitResult.CONTINUE : r;
        String[] names = f(p).list();
        if (names != null) for (String n : names) {
            r = walk(p.resolve(n), v);
            if (r == FileVisitResult.TERMINATE) return r;
            if (r == FileVisitResult.SKIP_SIBLINGS) break;
        }
        return v.postVisitDirectory(p, null);
    }
}
