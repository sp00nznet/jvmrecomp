/* jvmrecomp classlib -- our own java.net.URI (MIT): scheme, path and the
 * string. ponytail: no authority/query/fragment parsing beyond splitting
 * them off, no normalization or resolution. */
package java.net;

public final class URI implements Comparable<URI> {
    private final String string, scheme, path;
    public URI(String s) throws URISyntaxException {
        if (s == null) throw new NullPointerException();
        string = s;
        int colon = s.indexOf(':'), slash = s.indexOf('/');
        scheme = colon > 1 && (slash < 0 || colon < slash) ? s.substring(0, colon) : null;
        String rest = scheme == null ? s : s.substring(colon + 1);
        if (rest.startsWith("//")) { int p = rest.indexOf('/', 2); rest = p < 0 ? "" : rest.substring(p); }
        int q = rest.indexOf('?'); if (q >= 0) rest = rest.substring(0, q);
        int h = rest.indexOf('#'); if (h >= 0) rest = rest.substring(0, h);
        path = rest.replace("%20", " ");
    }
    public static URI create(String s) {
        try { return new URI(s); } catch (URISyntaxException e) { throw new IllegalArgumentException(e.getMessage()); }
    }
    public String getScheme() { return scheme; }
    public String getPath() { return path; }
    public URL toURL() throws MalformedURLException { return new URL(string); }
    /* path relativization of hierarchical URIs with the same scheme (the
     * JDK's rule: o's path must start with this one's) */
    public URI relativize(URI o) {
        if (scheme == null ? o.scheme != null : !scheme.equalsIgnoreCase(String.valueOf(o.scheme))) return o;
        String p = path.endsWith("/") ? path : path + "/";
        if (!o.path.startsWith(p) && !o.path.equals(path)) return o;
        return create(o.path.equals(path) ? "" : o.path.substring(p.length()));
    }
    public URI resolve(String s) { return resolve(create(s)); }
    public URI resolve(URI o) {
        if (o.scheme != null || o.path.startsWith("/")) return o;
        int i = path.lastIndexOf('/');
        String base = string.substring(0, string.length() - (path.length() - i - 1));
        return create(base + o.string);
    }
    public URI normalize() { return this; }
    public int compareTo(URI o) { return string.compareTo(o.string); }
    public boolean equals(Object o) { return o instanceof URI u && u.string.equals(string); }
    public int hashCode() { return string.hashCode(); }
    public String toString() { return string; }
}
