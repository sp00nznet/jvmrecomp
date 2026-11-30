/* jvmrecomp classlib -- our own java.util.regex.Matcher (MIT): backtracking
 * over Pattern's tree with continuations. Groups, find/matches/lookingAt,
 * regions, replacement with $n and ${name}, appendReplacement/Tail. */
package java.util.regex;

import java.util.function.Function;

public final class Matcher implements MatchResult {
    private Pattern pat;
    private CharSequence in;
    private int from, to;               /* the region */
    private int[] g;                    /* group bounds, 2 per group; -1 unset */
    private int searchAt, appendAt, lastEnd;
    private boolean matched;

    Matcher(Pattern p, CharSequence input) { pat = p; in = input; reset(); }

    public Pattern pattern() { return pat; }
    public Matcher usePattern(Pattern p) { pat = p; g = new int[2 * (p.groupCount + 1)]; for (int k = 0; k < g.length; k++) g[k] = -1; matched = false; return this; }
    public Matcher reset() {
        from = 0; to = in.length(); searchAt = 0; appendAt = 0; lastEnd = 0; matched = false;
        g = new int[2 * (pat.groupCount + 1)];
        for (int k = 0; k < g.length; k++) g[k] = -1;
        return this;
    }
    public Matcher reset(CharSequence input) { in = input; return reset(); }
    public Matcher region(int start, int end) {
        if (start < 0 || end > in.length() || start > end) throw new IndexOutOfBoundsException();
        reset(); from = start; to = end; searchAt = start;
        return this;
    }
    public int regionStart() { return from; }
    public int regionEnd() { return to; }

    /* ---- the engine ---- */
    private interface Cont { boolean run(int pos); }

    private char at(int i) { return in.charAt(i); }
    private static boolean eqci(char a, char b) {
        return a == b || Character.toUpperCase(a) == Character.toUpperCase(b) || Character.toLowerCase(a) == Character.toLowerCase(b);
    }
    private boolean word(int i) {
        if (i < 0 || i >= in.length()) return false;
        char c = at(i);
        return Character.isLetterOrDigit(c) || c == '_';
    }
    private static boolean lineEnd(char c) { return c == '\n' || c == '\r' || c == '\u0085' || c == ' ' || c == ' '; }

    private boolean m(Pattern.Node n, int pos, Cont k) {
        if (n instanceof Pattern.Chr c) {
            if (pos >= to) return false;
            char x = at(pos);
            return (x == c.c || (c.ci && eqci(x, c.c))) && k.run(pos + 1);
        }
        if (n instanceof Pattern.Any a) {
            if (pos >= to) return false;
            return (a.dotall || !lineEnd(at(pos))) && k.run(pos + 1);
        }
        if (n instanceof Pattern.Cls c) return pos < to && c.has(at(pos)) && k.run(pos + 1);
        if (n instanceof Pattern.Seq q) return seq(q, 0, pos, k);
        if (n instanceof Pattern.Alt a) {
            for (Pattern.Node x : a.alts) if (m(x, pos, k)) return true;
            return false;
        }
        if (n instanceof Pattern.Group gr) {
            int i = 2 * gr.index, s0 = g[i], e0 = g[i + 1];
            if (m(gr.body, pos, p -> {
                int s1 = g[i], e1 = g[i + 1];
                g[i] = pos; g[i + 1] = p;
                if (k.run(p)) return true;
                g[i] = s1; g[i + 1] = e1;
                return false;
            })) return true;
            g[i] = s0; g[i + 1] = e0;
            return false;
        }
        if (n instanceof Pattern.Rep r) return rep(r, 0, pos, -1, k);
        if (n instanceof Pattern.Assert a) return asrt(a, pos) && k.run(pos);
        if (n instanceof Pattern.Look l) {
            int[] saved = g.clone();
            boolean ok;
            if (l.ahead) {
                int savedTo = to;
                ok = m(l.body, pos, p -> true);
                to = savedTo;
            } else {
                int st = pos - l.width;
                ok = st >= from && m(l.body, st, p -> p == pos);
            }
            if (l.neg) { g = saved; return !ok && k.run(pos); }
            if (!ok) { g = saved; return false; }
            if (k.run(pos)) return true;
            g = saved;
            return false;
        }
        if (n instanceof Pattern.BackRef b) {
            int s = g[2 * b.index], e = g[2 * b.index + 1];
            if (s < 0) return false;
            int len = e - s;
            if (pos + len > to) return false;
            for (int i = 0; i < len; i++) {
                char x = at(pos + i), y = at(s + i);
                if (x != y && !(b.ci && eqci(x, y))) return false;
            }
            return k.run(pos + len);
        }
        throw new IllegalStateException("regex node");
    }
    private boolean seq(Pattern.Seq q, int idx, int pos, Cont k) {
        if (idx == q.items.size()) return k.run(pos);
        return m(q.items.get(idx), pos, p -> seq(q, idx + 1, p, k));
    }
    /* count: iterations so far; last: where the previous one ended (an
     * empty iteration stops the loop) */
    private boolean rep(Pattern.Rep r, int count, int pos, int last, Cont k) {
        if (count >= r.min && pos == last) return false;          /* no progress */
        if (r.lazy) {
            if (count >= r.min && k.run(pos)) return true;
            return count < r.max && m(r.body, pos, p -> rep(r, count + 1, p, pos, k));
        }
        if (count < r.max && m(r.body, pos, p -> rep(r, count + 1, p, pos, k))) return true;
        return count >= r.min && k.run(pos);
    }
    private boolean asrt(Pattern.Assert a, int pos) {
        switch (a.kind) {
            case '^': return pos == from || (a.multi && pos > 0 && lineEnd(at(pos - 1)) && pos < to);
            case '$':
                if (pos == to) return true;
                if (a.multi) return lineEnd(at(pos));
                return pos == to - 1 && at(pos) == '\n' || (pos == to - 2 && at(pos) == '\r' && at(pos + 1) == '\n');
            case 'A': return pos == from;
            case 'z': return pos == to;
            case 'Z': return pos == to || (pos == to - 1 && lineEnd(at(pos)));
            case 'G': return pos == lastEnd;
            case 'b': return word(pos - 1) != word(pos);
            case 'B': return word(pos - 1) == word(pos);
            default: return false;
        }
    }
    private boolean tryAt(int start, boolean anchoredEnd) {
        for (int k = 0; k < g.length; k++) g[k] = -1;
        boolean ok = m(pat.root, start, p -> {
            if (anchoredEnd && p != to) return false;
            g[0] = start; g[1] = p;
            return true;
        });
        matched = ok;
        return ok;
    }

    public boolean matches() { boolean ok = tryAt(from, true); if (ok) { lastEnd = g[1]; } return ok; }
    public boolean lookingAt() { boolean ok = tryAt(from, false); if (ok) lastEnd = g[1]; return ok; }
    public boolean find() {
        int start = searchAt;
        if (start > to) { matched = false; return false; }
        for (int s = start; s <= to; s++) {
            if (tryAt(s, false)) {
                searchAt = g[1] == g[0] ? g[1] + 1 : g[1];
                lastEnd = g[1];
                return true;
            }
        }
        searchAt = to + 1;
        matched = false;
        return false;
    }
    public boolean find(int start) {
        if (start < 0 || start > in.length()) throw new IndexOutOfBoundsException("Illegal start index");
        reset();
        searchAt = start;
        return find();
    }
    public boolean hitEnd() { return searchAt > to; }

    /* ---- results ---- */
    private void check() { if (!matched) throw new IllegalStateException("No match found"); }
    private int idx(String name) {
        Integer i = pat.names.get(name);
        if (i == null) throw new IllegalArgumentException("No group with name <" + name + ">");
        return i;
    }
    public int groupCount() { return pat.groupCount; }
    public int start() { check(); return g[0]; }
    public int end() { check(); return g[1]; }
    public int start(int i) { check(); if (i < 0 || i > pat.groupCount) throw new IndexOutOfBoundsException("No group " + i); return g[2 * i]; }
    public int end(int i) { check(); if (i < 0 || i > pat.groupCount) throw new IndexOutOfBoundsException("No group " + i); return g[2 * i + 1]; }
    public int start(String name) { return start(idx(name)); }
    public int end(String name) { return end(idx(name)); }
    public String group() { return group(0); }
    public String group(int i) {
        int s = start(i);
        return s < 0 ? null : in.subSequence(s, g[2 * i + 1]).toString();
    }
    public String group(String name) { return group(idx(name)); }
    public MatchResult toMatchResult() {
        Matcher copy = new Matcher(pat, in.toString());
        copy.g = g.clone();
        copy.matched = matched;
        return copy;
    }

    /* ---- replacement ---- */
    public static String quoteReplacement(String s) {
        if (s.indexOf('\\') < 0 && s.indexOf('$') < 0) return s;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' || c == '$') sb.append('\\');
            sb.append(c);
        }
        return sb.toString();
    }
    private void expand(String rep, StringBuilder out) {
        for (int i = 0; i < rep.length(); i++) {
            char c = rep.charAt(i);
            if (c == '\\') {
                if (++i >= rep.length()) throw new IllegalArgumentException("character to be escaped is missing");
                out.append(rep.charAt(i));
            } else if (c == '$') {
                if (++i >= rep.length()) throw new IllegalArgumentException("Illegal group reference: group index is missing");
                String v;
                if (rep.charAt(i) == '{') {
                    int e = rep.indexOf('}', i);
                    v = group(rep.substring(i + 1, e));
                    i = e;
                } else {
                    if (!Character.isDigit(rep.charAt(i))) throw new IllegalArgumentException("Illegal group reference");
                    int n = rep.charAt(i) - '0';
                    while (i + 1 < rep.length() && Character.isDigit(rep.charAt(i + 1)) && n * 10 + (rep.charAt(i + 1) - '0') <= pat.groupCount)
                        n = n * 10 + (rep.charAt(++i) - '0');
                    if (n > pat.groupCount) throw new IndexOutOfBoundsException("No group " + n);
                    v = group(n);
                }
                if (v != null) out.append(v);
            } else out.append(c);
        }
    }
    public Matcher appendReplacement(StringBuffer sb, String rep) {
        check();
        StringBuilder t = new StringBuilder();
        t.append(in, appendAt, g[0]);
        expand(rep, t);
        sb.append(t.toString());
        appendAt = g[1];
        return this;
    }
    public Matcher appendReplacement(StringBuilder sb, String rep) {
        check();
        sb.append(in, appendAt, g[0]);
        expand(rep, sb);
        appendAt = g[1];
        return this;
    }
    public StringBuffer appendTail(StringBuffer sb) { sb.append(in.subSequence(appendAt, in.length()).toString()); return sb; }
    public StringBuilder appendTail(StringBuilder sb) { sb.append(in, appendAt, in.length()); return sb; }
    public String replaceAll(String rep) {
        reset();
        StringBuilder sb = new StringBuilder();
        while (find()) appendReplacement(sb, rep);
        return appendTail(sb).toString();
    }
    public String replaceAll(Function<MatchResult, String> f) {
        reset();
        StringBuilder sb = new StringBuilder();
        while (find()) appendReplacement(sb, f.apply(this));
        return appendTail(sb).toString();
    }
    public String replaceFirst(String rep) {
        reset();
        StringBuilder sb = new StringBuilder();
        if (find()) appendReplacement(sb, rep);
        return appendTail(sb).toString();
    }
    public String toString() { return "java.util.regex.Matcher[pattern=" + pat + " region=" + from + "," + to + " lastmatch=" + (matched ? group() : "") + "]"; }
}
