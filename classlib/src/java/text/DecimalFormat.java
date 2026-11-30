/* jvmrecomp classlib -- our own java.text.DecimalFormat (MIT): patterns
 * of '#', '0', ',', '.', '%', and literal prefix/suffix text; HALF_EVEN
 * rounding. ponytail: no exponent patterns, no parse(), no locales. */
package java.text;

public class DecimalFormat extends NumberFormat {
    private String prefix = "", suffix = "";
    private boolean percent;
    private int groupSize = 3;

    public DecimalFormat() { this("#,##0.###"); }
    public DecimalFormat(String pattern) { applyPattern(pattern); }
    public DecimalFormat(String pattern, DecimalFormatSymbols symbols) { applyPattern(pattern); }

    public void applyPattern(String p) {
        int semi = p.indexOf(';');
        if (semi >= 0) p = p.substring(0, semi);
        int i = 0, n = p.length();
        StringBuilder pre = new StringBuilder();
        while (i < n && "#0,.".indexOf(p.charAt(i)) < 0) { char c = p.charAt(i++); if (c == '%') percent = true; else if (c != '\'') pre.append(c); }
        int start = i;
        while (i < n && "#0,.".indexOf(p.charAt(i)) >= 0) i++;
        String num = p.substring(start, i);
        StringBuilder suf = new StringBuilder();
        while (i < n) { char c = p.charAt(i++); if (c == '%') percent = true; else if (c != '\'') suf.append(c); }
        prefix = pre.toString(); suffix = suf.toString();
        int dot = num.indexOf('.');
        String ip = dot < 0 ? num : num.substring(0, dot), fp = dot < 0 ? "" : num.substring(dot + 1);
        int comma = ip.lastIndexOf(',');
        grouping = comma >= 0;
        if (grouping) groupSize = ip.length() - comma - 1;
        minInt = 0;
        for (int k = 0; k < ip.length(); k++) if (ip.charAt(k) == '0') minInt++;
        minFrac = 0; maxFrac = 0;
        for (int k = 0; k < fp.length(); k++) { if (fp.charAt(k) == '0') minFrac++; if (fp.charAt(k) == '0' || fp.charAt(k) == '#') maxFrac++; }
    }

    public String format(double v) {
        if (Double.isNaN(v)) return "NaN";
        if (percent) v *= 100;
        boolean neg = v < 0 || (v == 0 && 1 / v < 0);
        double a = Math.abs(v);
        if (Double.isInfinite(a)) return (neg ? "-" : "") + prefix + "\u221e" + suffix;
        double scale = Math.pow(10, maxFrac);
        double r = Math.rint(a * scale);
        long whole = (long) Math.floor(r / scale);
        long frac = (long) (r - whole * scale);
        String ws = Long.toString(whole);
        while (ws.length() < minInt) ws = "0" + ws;
        if (ws.equals("0") && minInt == 0) ws = "";
        StringBuilder sb = new StringBuilder();
        if (neg && (whole != 0 || frac != 0)) sb.append('-');
        sb.append(prefix);
        if (grouping && groupSize > 0) {
            int first = ws.length() % groupSize;
            for (int k = 0; k < ws.length(); k++) {
                if (k > 0 && (k - first) % groupSize == 0) sb.append(',');
                sb.append(ws.charAt(k));
            }
        } else sb.append(ws);
        if (maxFrac > 0) {
            String fs = Long.toString(frac);
            while (fs.length() < maxFrac) fs = "0" + fs;
            int end = fs.length();
            while (end > minFrac && fs.charAt(end - 1) == '0') end--;
            if (end > 0) sb.append('.').append(fs, 0, end);
        }
        if (sb.length() == 0 || sb.toString().equals("-")) sb.append('0');
        sb.append(suffix);
        if (percent) sb.append('%');
        return sb.toString();
    }
}
