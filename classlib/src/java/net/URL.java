/* jvmrecomp classlib -- our own java.net.URL (MIT): a parsed spec.
 * ponytail: no connections (openConnection/openStream throw IOException). */
package java.net;

import java.io.IOException;
import java.io.InputStream;

public final class URL {
    private final String spec;
    private final URI uri;
    public URL(String spec) throws MalformedURLException {
        if (spec == null) throw new MalformedURLException("null");
        this.spec = spec;
        try { uri = new URI(spec); } catch (URISyntaxException e) { throw new MalformedURLException(spec); }
        if (uri.getScheme() == null) throw new MalformedURLException("no protocol: " + spec);
    }
    public String getProtocol() { return uri.getScheme(); }
    public String getPath() { return uri.getPath(); }
    public String getFile() { return uri.getPath(); }
    public URI toURI() throws URISyntaxException { return uri; }
    public String toExternalForm() { return spec; }
    public InputStream openStream() throws IOException { throw new IOException("jvmrecomp: no URL connections"); }
    public boolean equals(Object o) { return o instanceof URL u && u.spec.equals(spec); }
    public int hashCode() { return spec.hashCode(); }
    public String toString() { return spec; }
}
