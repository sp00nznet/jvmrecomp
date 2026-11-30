/* jvmrecomp classlib -- our own java.io.File (MIT). */
package java.io;

/* paths only, plus exists/length/isDirectory through the C runtime */
public class File {
    public static final String separator = "/";
    public static final char separatorChar = '/';
    public static final String pathSeparator = ":";
    public static final char pathSeparatorChar = ':';
    private final String path;
    public File(String path) { this.path = path.replace('\\', '/'); }
    public File(String parent, String child) { this(parent == null ? child : parent + "/" + child); }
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
    public boolean equals(Object o) { return o instanceof File f && f.path.equals(path); }
    public int hashCode() { return path.hashCode() ^ 1234321; }

    private static native String cwd0();
    private static native int stat0(String path);      /* -1 missing, 0 file, 1 directory */
    private static native long size0(String path);
}
