/* jvmrecomp classlib -- our own java.util.Properties (MIT): String keys
 * and values over a Hashtable, with defaults and the .properties text
 * format (key=value / key: value, # and ! comments, line continuations,
 * \\ escapes). ponytail: no XML, no \\uXXXX in store(). */
package java.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;

public class Properties extends Hashtable<Object, Object> {
    protected Properties defaults;
    public Properties() {}
    public Properties(Properties defaults) { this.defaults = defaults; }
    public Properties(int initialCapacity) { super(initialCapacity); }

    public String getProperty(String key) {
        Object v = super.get(key);
        String s = v instanceof String ? (String) v : null;
        return s == null && defaults != null ? defaults.getProperty(key) : s;
    }
    public String getProperty(String key, String def) { String v = getProperty(key); return v == null ? def : v; }
    public synchronized Object setProperty(String key, String value) { return put(key, value); }
    public Set<String> stringPropertyNames() {
        Set<String> s = new HashSet<>();
        if (defaults != null) s.addAll(defaults.stringPropertyNames());
        for (Object k : keySet()) if (k instanceof String && get(k) instanceof String) s.add((String) k);
        return s;
    }

    public synchronized void load(InputStream in) throws IOException { load(new InputStreamReader(in)); }
    public synchronized void load(Reader r) throws IOException {
        StringBuilder all = new StringBuilder();
        char[] buf = new char[4096];
        int n;
        while ((n = r.read(buf, 0, buf.length)) > 0) all.append(new String(buf, 0, n));
        String[] lines = all.toString().replace("\r\n", "\n").replace('\r', '\n').split("\n");
        StringBuilder logical = null;
        for (String raw : lines) {
            String line = logical == null ? stripLeading(raw) : logical.append(stripLeading(raw)).toString();
            logical = null;
            if (line.isEmpty() || line.charAt(0) == '#' || line.charAt(0) == '!') continue;
            int bs = 0;
            for (int i = line.length() - 1; i >= 0 && line.charAt(i) == '\\'; i--) bs++;
            if (bs % 2 == 1) { logical = new StringBuilder(line.substring(0, line.length() - 1)); continue; }
            int i = 0;
            StringBuilder key = new StringBuilder();
            while (i < line.length()) {
                char c = line.charAt(i);
                if (c == '\\' && i + 1 < line.length()) { key.append(unescape(line.charAt(++i))); i++; continue; }
                if (c == '=' || c == ':' || c == ' ' || c == '\t') break;
                key.append(c); i++;
            }
            while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) i++;
            if (i < line.length() && (line.charAt(i) == '=' || line.charAt(i) == ':')) i++;
            while (i < line.length() && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) i++;
            StringBuilder val = new StringBuilder();
            for (; i < line.length(); i++) {
                char c = line.charAt(i);
                if (c == '\\' && i + 1 < line.length()) {
                    char e = line.charAt(++i);
                    if (e == 'u' && i + 4 < line.length()) { val.append((char) Integer.parseInt(line.substring(i + 1, i + 5), 16)); i += 4; }
                    else val.append(unescape(e));
                } else val.append(c);
            }
            put(key.toString(), val.toString());
        }
    }
    private static String stripLeading(String s) {
        int i = 0;
        while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\t' || s.charAt(i) == '\f')) i++;
        return s.substring(i);
    }
    private static char unescape(char c) {
        switch (c) { case 't': return '\t'; case 'n': return '\n'; case 'r': return '\r'; case 'f': return '\f'; default: return c; }
    }
    public void store(Writer w, String comments) throws IOException {
        if (comments != null) w.write("#" + comments + "\n");
        for (Map.Entry<Object, Object> e : entrySet()) w.write(e.getKey() + "=" + e.getValue() + "\n");
        w.flush();
    }
    public void store(OutputStream out, String comments) throws IOException {
        StringBuilder sb = new StringBuilder();
        if (comments != null) sb.append('#').append(comments).append('\n');
        for (Map.Entry<Object, Object> e : entrySet()) sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        byte[] b = sb.toString().getBytes("UTF-8");
        out.write(b, 0, b.length);
        out.flush();
    }
}
