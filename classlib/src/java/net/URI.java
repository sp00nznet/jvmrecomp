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
    public int compareTo(URI o) { return string.compareTo(o.string); }
    public boolean equals(Object o) { return o instanceof URI u && u.string.equals(string); }
    public int hashCode() { return string.hashCode(); }
    public String toString() { return string; }
}
