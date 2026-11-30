/* jvmrecomp classlib -- our own java.text.SimpleDateFormat (MIT): formatting
 * only. Pattern letters y M d H h k K m s S a E (count = width; MMM/MMMM
 * and E names in English) and 'quoted' text, in the default time zone.
 * ponytail: no parse(), no week/era/zone letters (z, Z, X print nothing). */
package java.text;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class SimpleDateFormat extends DateFormat {
    private static final String[] MONTHS = { "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December" };
    private static final String[] DAYS = { "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday",
        "Friday", "Saturday" };
    private String pattern;

    public SimpleDateFormat() { this("M/d/yy, h:mm a"); }
    public SimpleDateFormat(String pattern) {
        if (pattern == null) throw new NullPointerException();
        this.pattern = pattern;
    }
    public SimpleDateFormat(String pattern, Locale locale) { this(pattern); }
    public void applyPattern(String p) { pattern = p; }
    public String toPattern() { return pattern; }

    private static void pad(StringBuilder sb, int v, int width) {
        String s = Integer.toString(v);
        for (int i = s.length(); i < width; i++) sb.append('0');
        sb.append(s);
    }

    public synchronized String format(Date date) {
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        StringBuilder sb = new StringBuilder();
        String p = pattern;
        int n = p.length();
        for (int i = 0; i < n; ) {
            char ch = p.charAt(i);
            if (ch == '\'') {
                int j = i + 1;
                if (j < n && p.charAt(j) == '\'') { sb.append('\''); i += 2; continue; }
                while (j < n && p.charAt(j) != '\'') sb.append(p.charAt(j++));
                i = j + 1;
                continue;
            }
            if (!((ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z'))) { sb.append(ch); i++; continue; }
            int k = i;
            while (k < n && p.charAt(k) == ch) k++;
            int w = k - i;
            i = k;
            switch (ch) {
                case 'y': {
                    int y = c.get(Calendar.YEAR);
                    if (w == 2) pad(sb, y % 100, 2); else pad(sb, y, w);
                    break;
                }
                case 'M': {
                    int m = c.get(Calendar.MONTH);
                    if (w >= 4) sb.append(MONTHS[m]);
                    else if (w == 3) sb.append(MONTHS[m].substring(0, 3));
                    else pad(sb, m + 1, w);
                    break;
                }
                case 'd': pad(sb, c.get(Calendar.DAY_OF_MONTH), w); break;
                case 'H': pad(sb, c.get(Calendar.HOUR_OF_DAY), w); break;
                case 'k': { int h = c.get(Calendar.HOUR_OF_DAY); pad(sb, h == 0 ? 24 : h, w); break; }
                case 'K': pad(sb, c.get(Calendar.HOUR_OF_DAY) % 12, w); break;
                case 'h': { int h = c.get(Calendar.HOUR_OF_DAY) % 12; pad(sb, h == 0 ? 12 : h, w); break; }
                case 'm': pad(sb, c.get(Calendar.MINUTE), w); break;
                case 's': pad(sb, c.get(Calendar.SECOND), w); break;
                case 'S': pad(sb, c.get(Calendar.MILLISECOND), w); break;
                case 'a': sb.append(c.get(Calendar.HOUR_OF_DAY) < 12 ? "AM" : "PM"); break;
                case 'E': {
                    String d = DAYS[c.get(Calendar.DAY_OF_WEEK) - 1];
                    sb.append(w >= 4 ? d : d.substring(0, 3));
                    break;
                }
                default: break;
            }
        }
        return sb.toString();
    }
}
