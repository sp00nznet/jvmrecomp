/* jvmrecomp classlib -- our own java.security.CodeSource (MIT). */
package java.security;

import java.net.URL;

public class CodeSource {
    private final URL location;
    public CodeSource(URL location, java.security.cert.Certificate[] certs) { this.location = location; }
    public final URL getLocation() { return location; }
}
