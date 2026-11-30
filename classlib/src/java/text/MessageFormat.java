/* jvmrecomp classlib -- our own java.text.MessageFormat (MIT): {n}
 * arguments (String.valueOf; numbers through NumberFormat) and '' quoting.
 * ponytail: no {n,type,style} sub-formats beyond the argument index. */
package java.text;

public class MessageFormat {
    private final String pattern;
    public MessageFormat(String pattern) { this.pattern = pattern; }
    public static String format(String pattern, Object... args) { return new MessageFormat(pattern).format(args); }
    public final String format(Object[] args) {
        StringBuilder sb = new StringBuilder();
        String p = pattern;
        boolean quoted = false;
        for (int i = 0; i < p.length(); i++) {
            char c = p.charAt(i);
            if (c == '\'') {
                if (i + 1 < p.length() && p.charAt(i + 1) == '\'') { sb.append('\''); i++; }
                else quoted = !quoted;
            } else if (c == '{' && !quoted) {
                int end = p.indexOf('}', i);
                if (end < 0) { sb.append(p.substring(i)); break; }
                String spec = p.substring(i + 1, end);
                int comma = spec.indexOf(',');
                int idx = Integer.parseInt((comma < 0 ? spec : spec.substring(0, comma)).trim());
                Object a = args != null && idx < args.length ? args[idx] : null;
                if (args == null || idx >= args.length) sb.append('{').append(idx).append('}');
                else if (a instanceof Number nb && !(a instanceof Integer || a instanceof Long || a instanceof Short || a instanceof Byte))
                    sb.append(NumberFormat.getInstance().format(nb.doubleValue()));
                else if (a instanceof Number nb) sb.append(NumberFormat.getInstance().format(nb.longValue()));
                else sb.append(String.valueOf(a));
                i = end;
            } else sb.append(c);
        }
        return sb.toString();
    }
}
