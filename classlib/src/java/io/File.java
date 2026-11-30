/* jvmrecomp classlib -- our own java.io.File (MIT). */
package java.io;

/* paths, and the file system through the C runtime (runtime/src/fileio.c);
 * ponytail: no toURI yet */
public class File {
    public static final String separator = "/";
    public static final char separatorChar = '/';
    public static final String pathSeparator = ":";
    public static final char pathSeparatorChar = ':';
    private final String path;
    public File(String path) { this.path = path.replace('\\', '/'); }
    public File(String parent, String child) { this(parent == null ? child : parent + "/" + child); }
    public File(java.net.URI uri) {
        if (!"file".equalsIgnoreCase(uri.getScheme())) throw new IllegalArgumentException("URI scheme is not \"file\"");
        String p = uri.getPath();
        if (p.length() > 2 && p.charAt(0) == '/' && p.charAt(2) == ':') p = p.substring(1);   /* /C:/x */
        this.path = p;
    }
    public File(File parent, String child) { this(parent == null ? child : parent.path + "/" + child); }
    public String getPath() { return path; }
    public String getName() { int i = path.lastIndexOf('/'); return i < 0 ? path : path.substring(i + 1); }
    public String getParent() { int i = path.lastIndexOf('/'); return i <= 0 ? null : path.substring(0, i); }
    public File getParentFile() { String p = getParent(); return p == null ? null : new File(p); }
    public boolean isAbsolute() { return path.startsWith("/") || (path.length() > 1 && path.charAt(1) == ':'); }
    public String getAbsolutePath() { return isAbsolute() ? path : cwd0() + "/" + path; }
    public File getAbsoluteFile() { return new File(getAbsolutePath()); }
    public File getCanonicalFile() { return getAbsoluteFile(); }
    public String getCanonicalPath() { return getAbsolutePath(); }
    public boolean exists() { return stat0(path) >= 0; }
    public boolean isFile() { return stat0(path) == 0; }
    public boolean isDirectory() { return stat0(path) == 1; }
    public long length() { return size0(path); }
    public String toString() { return path; }
    public java.nio.file.Path toPath() { return java.nio.file.Path.of(path); }
    public java.net.URI toURI() { return java.net.URI.create("file:" + (getAbsolutePath().startsWith("/") ? "" : "/") + getAbsolutePath()); }
    public boolean equals(Object o) { return o instanceof File f && f.path.equals(path); }
    public int hashCode() { return path.hashCode() ^ 1234321; }

    public long lastModified() { return mtime0(path); }
    public boolean canRead() { return access0(path, 4); }
    public boolean canWrite() { return access0(path, 2); }
    public boolean setReadable(boolean b, boolean owner) { return exists(); }
    public boolean setWritable(boolean b, boolean owner) { return exists(); }
    public boolean setExecutable(boolean b, boolean owner) { return exists(); }
    public boolean mkdir() { return mkdir0(path); }
    public boolean mkdirs() {
        if (exists()) return false;
        if (mkdir()) return true;
        File p = getParentFile();
        return p != null && (p.mkdirs() || p.exists()) && mkdir();
    }
    public boolean delete() { return delete0(path); }
    public boolean renameTo(File dest) { return rename0(path, dest.path); }
    public boolean createNewFile() throws IOException {
        int r = create0(path);
        if (r < 0) throw new IOException("cannot create " + path);
        return r == 1;
    }
    public String[] list() { return list0(path); }
    public String[] list(FilenameFilter filter) {
        String[] all = list0(path);
        if (all == null || filter == null) return all;
        int n = 0;
        for (String s : all) if (filter.accept(this, s)) n++;
        String[] r = new String[n];
        n = 0;
        for (String s : all) if (filter.accept(this, s)) r[n++] = s;
        return r;
    }
    public File[] listFiles() { return listFiles((FilenameFilter) null); }
    public File[] listFiles(FilenameFilter filter) {
        String[] names = list(filter);
        if (names == null) return null;
        File[] r = new File[names.length];
        for (int i = 0; i < names.length; i++) r[i] = new File(this, names[i]);
        return r;
    }
    public File[] listFiles(FileFilter filter) {
        File[] all = listFiles();
        if (all == null || filter == null) return all;
        int n = 0;
        for (File f : all) if (filter.accept(f)) n++;
        File[] r = new File[n];
        n = 0;
        for (File f : all) if (filter.accept(f)) r[n++] = f;
        return r;
    }

    private static native String cwd0();
    private static native boolean mkdir0(String path);
    private static native boolean delete0(String path);
    private static native boolean rename0(String from, String to);
    private static native long mtime0(String path);
    private static native int create0(String path);
    private static native String[] list0(String path);
    private static native boolean access0(String path, int mode);
    private static native int stat0(String path);      /* -1 missing, 0 file, 1 directory */
    private static native long size0(String path);
}
