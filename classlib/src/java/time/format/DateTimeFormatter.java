/* jvmrecomp classlib -- our own java.time.format.DateTimeFormatter (MIT):
 * ofPattern with y M d H h m s S a and 'quoted' text, formatting only. */
package java.time.format;

import java.time.LocalDateTime;

public final class DateTimeFormatter {
    private final String pattern;
    private DateTimeFormatter(String p) { pattern = p; }
    public static DateTimeFormatter ofPattern(String p) { return new DateTimeFormatter(p); }
    public static DateTimeFormatter ofPattern(String p, java.util.Locale l) { return new DateTimeFormatter(p); }
    private static void pad(StringBuilder sb, int v, int w) {
        String s = Integer.toString(v);
        for (int i = s.length(); i < w; i++) sb.append('0');
        sb.append(s);
    }
    public String format(LocalDateTime t) {
        StringBuilder sb = new StringBuilder();
        String p = pattern;
        for (int i = 0; i < p.length(); ) {
            char c = p.charAt(i);
            if (c == '\'') {
                int j = i + 1;
                while (j < p.length() && p.charAt(j) != '\'') sb.append(p.charAt(j++));
                i = j + 1;
                continue;
            }
            if (!Character.isLetter(c)) { sb.append(c); i++; continue; }
            int k = i;
            while (k < p.length() && p.charAt(k) == c) k++;
            int n = k - i;
            i = k;
            switch (c) {
                case 'y': case 'u': if (n == 2) pad(sb, t.getYear() % 100, 2); else pad(sb, t.getYear(), n); break;
                case 'M': pad(sb, t.getMonthValue(), n); break;
                case 'd': pad(sb, t.getDayOfMonth(), n); break;
                case 'H': pad(sb, t.getHour(), n); break;
                case 'h': { int h = t.getHour() % 12; pad(sb, h == 0 ? 12 : h, n); break; }
                case 'm': pad(sb, t.getMinute(), n); break;
                case 's': pad(sb, t.getSecond(), n); break;
                case 'S': { String ns = Integer.toString(t.getNano() + 1000000000).substring(1); sb.append(ns, 0, Math.min(n, 9)); break; }
                case 'a': sb.append(t.getHour() < 12 ? "AM" : "PM"); break;
                default: break;
            }
        }
        return sb.toString();
    }
}
