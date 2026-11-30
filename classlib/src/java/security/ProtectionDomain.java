/* jvmrecomp classlib -- our own java.security.ProtectionDomain (MIT).
 * Every lifted class shares one: its code source is the java.class.path
 * property (as the host sets it; "app.jar" if unset), as a file: URL. */
package java.security;

import java.io.File;
import java.net.URL;

public class ProtectionDomain {
    private final CodeSource source;
    public ProtectionDomain(CodeSource source, Object permissions) { this.source = source; }
    public final CodeSource getCodeSource() { return source; }

    private static ProtectionDomain shared;
    /* the runtime's Class.getProtectionDomain() */
    static synchronized ProtectionDomain jvmrecompDefault() {
        if (shared == null) {
            String cp = System.getProperty("java.class.path");
            if (cp == null || cp.isEmpty()) cp = "app.jar";
            URL u;
            try { u = new URL("file:" + new File(cp).getAbsolutePath().replace('\\', '/')); }
            catch (java.net.MalformedURLException e) { u = null; }
            shared = new ProtectionDomain(new CodeSource(u, null), null);
        }
        return shared;
    }
}
