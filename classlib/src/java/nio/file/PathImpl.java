/* jvmrecomp classlib -- the default file system's Path (MIT). Paths keep
 * '/' separators ('\\' is read as '/'); "C:/x" and "/x" are absolute. */
package java.nio.file;

import java.io.File;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

final class PathImpl implements Path {
    private final String path;

    PathImpl(String path) { this.path = clean(path); }

    static Path of(String first, String... more) {
        if (first == null) throw new NullPointerException();
        StringBuilder sb = new StringBuilder(first);
        for (String m : more) {
            if (m.isEmpty()) continue;
            if (sb.length() > 0 && sb.charAt(sb.length() - 1) != '/') sb.append('/');
            sb.append(m);
        }
        return new PathImpl(sb.toString());
    }

    private static String clean(String p) {
        p = p.replace('\\', '/');
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c == '/' && sb.length() > 0 && sb.charAt(sb.length() - 1) == '/') continue;
            sb.append(c);
        }
        if (sb.length() > 1 && sb.charAt(sb.length() - 1) == '/' && !(sb.length() == 3 && sb.charAt(1) == ':'))
            sb.setLength(sb.length() - 1);
        return sb.toString();
    }

    private int rootLength() {
        if (path.startsWith("/")) return 1;
        if (path.length() >= 2 && path.charAt(1) == ':') return path.length() >= 3 && path.charAt(2) == '/' ? 3 : 2;
        return 0;
    }
    private List<String> names() {
        List<String> l = new ArrayList<>();
        for (String s : path.substring(rootLength()).split("/")) if (!s.isEmpty()) l.add(s);
        return l;
    }

    public boolean isAbsolute() { return rootLength() > 0; }
    public Path getRoot() { int r = rootLength(); return r == 0 ? null : new PathImpl(path.substring(0, r)); }
    public Path getFileName() {
        List<String> n = names();
        return n.isEmpty() ? (path.isEmpty() ? this : null) : new PathImpl(n.get(n.size() - 1));
    }
    public Path getParent() {
        int i = path.lastIndexOf('/');
        int r = rootLength();
        if (i < 0) return null;
        if (i < r) return path.length() > r ? new PathImpl(path.substring(0, r)) : null;
        return new PathImpl(path.substring(0, i));
    }
    public int getNameCount() { return path.isEmpty() ? 1 : names().size(); }
    public Path getName(int index) { return new PathImpl(names().get(index)); }
    public Path subpath(int begin, int end) {
        List<String> n = names();
        StringBuilder sb = new StringBuilder();
        for (int i = begin; i < end; i++) { if (i > begin) sb.append('/'); sb.append(n.get(i)); }
        return new PathImpl(sb.toString());
    }
    public boolean startsWith(Path other) {
        String o = other.toString();
        if (isAbsolute() != other.isAbsolute()) return false;
        return path.equals(o) || path.startsWith(o.endsWith("/") ? o : o + "/");
    }
    public boolean endsWith(Path other) {
        String o = other.toString();
        if (other.isAbsolute()) return path.equals(o);
        return path.equals(o) || path.endsWith("/" + o);
    }
    public Path normalize() {
        List<String> out = new ArrayList<>();
        for (String s : names()) {
            if (s.equals(".")) continue;
            if (s.equals("..") && !out.isEmpty() && !out.get(out.size() - 1).equals("..")) { out.remove(out.size() - 1); continue; }
            if (s.equals("..") && isAbsolute()) continue;
            out.add(s);
        }
        StringBuilder sb = new StringBuilder(path.substring(0, rootLength()));
        for (int i = 0; i < out.size(); i++) { if (i > 0) sb.append('/'); sb.append(out.get(i)); }
        return new PathImpl(sb.toString());
    }
    public Path resolve(Path other) {
        if (other.isAbsolute()) return other;
        String o = other.toString();
        if (o.isEmpty()) return this;
        if (path.isEmpty()) return other;
        return new PathImpl(path.endsWith("/") ? path + o : path + "/" + o);
    }
    public Path relativize(Path other) {
        List<String> a = names(), b = ((PathImpl) other).names();
        int i = 0;
        while (i < a.size() && i < b.size() && a.get(i).equals(b.get(i))) i++;
        StringBuilder sb = new StringBuilder();
        for (int k = i; k < a.size(); k++) { if (sb.length() > 0) sb.append('/'); sb.append(".."); }
        for (int k = i; k < b.size(); k++) { if (sb.length() > 0) sb.append('/'); sb.append(b.get(k)); }
        return new PathImpl(sb.toString());
    }
    public Path toAbsolutePath() { return isAbsolute() ? this : new PathImpl(new File(path).getAbsolutePath()); }
    public Path toRealPath(LinkOption... options) { return toAbsolutePath().normalize(); }
    public File toFile() { return new File(path.isEmpty() ? "." : path); }
    public FileSystem getFileSystem() { return FileSystems.getDefault(); }
    public Iterator<Path> iterator() {
        List<Path> l = new ArrayList<>();
        for (String s : names()) l.add(new PathImpl(s));
        return l.iterator();
    }
    public int compareTo(Path o) { return path.compareTo(o.toString()); }
    public boolean equals(Object o) { return o instanceof PathImpl p && p.path.equals(path); }
    public int hashCode() { return path.hashCode(); }
    public String toString() { return path; }
}
