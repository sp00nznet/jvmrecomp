/* jvmrecomp classlib -- our own java.util.regex.Pattern (MIT): a
 * backtracking matcher over a parsed tree. Literals, ., classes with ranges,
 * negation and \d \w \s (and capitals), \b \B ^ $ \A \z \Z, groups
 * (capturing, (?:), named (?<n>), (?=) (?!) (?<=) (?<!) for fixed literals),
 * alternation, greedy/lazy/possessive (as greedy) quantifiers * + ? {n,m},
 * backreferences \1 \k<n>, \Q..\E, flags i m s x (and inline (?i)).
 * ponytail: no \p{...} beyond a few POSIX names, no Unicode case folding,
 * lookbehind only over fixed-width content. */
package java.util.regex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class Pattern {
    public static final int UNIX_LINES = 1, CASE_INSENSITIVE = 2, COMMENTS = 4, MULTILINE = 8, LITERAL = 16,
        DOTALL = 32, UNICODE_CASE = 64, CANON_EQ = 128, UNICODE_CHARACTER_CLASS = 256;

    final String pattern;
    final int flags;
    Node root;
    int groupCount;
    final Map<String, Integer> names = new HashMap<>();

    /* ---- the tree ---- */
    static abstract class Node {}
    static final class Seq extends Node { final List<Node> items = new ArrayList<>(); }
    static final class Alt extends Node { final List<Node> alts = new ArrayList<>(); }
    static final class Chr extends Node { final char c; final boolean ci; Chr(char c, boolean ci) { this.c = c; this.ci = ci; } }
    static class Cls extends Node {
        final List<char[]> ranges = new ArrayList<>(); final List<Cls> subs = new ArrayList<>();
        boolean neg, ci;
        boolean has(char c) {
            boolean in = false;
            for (char[] r : ranges) if (c >= r[0] && c <= r[1]) { in = true; break; }
            if (!in && ci) {
                char u = Character.toUpperCase(c), l = Character.toLowerCase(c);
                for (char[] r : ranges) if ((u >= r[0] && u <= r[1]) || (l >= r[0] && l <= r[1])) { in = true; break; }
            }
            if (!in) for (Cls s : subs) if (s.has(c)) { in = true; break; }
            return in != neg;
        }
    }
    static final class Any extends Node { final boolean dotall; Any(boolean d) { dotall = d; } }
    static final class Group extends Node { final Node body; final int index; Group(Node b, int i) { body = b; index = i; } }
    static final class Look extends Node { final Node body; final boolean ahead, neg; final int width; Look(Node b, boolean a, boolean n, int w) { body = b; ahead = a; neg = n; width = w; } }
    static final class Rep extends Node { final Node body; final int min, max; final boolean lazy; Rep(Node b, int mn, int mx, boolean lz) { body = b; min = mn; max = mx; lazy = lz; } }
    static final class Assert extends Node { final char kind; final boolean multi; Assert(char k, boolean m) { kind = k; multi = m; } }
    static final class BackRef extends Node { final int index; final boolean ci; BackRef(int i, boolean c) { index = i; ci = c; } }

    private Pattern(String p, int f) {
        pattern = p;
        flags = f;
        if ((f & LITERAL) != 0) {
            Seq s = new Seq();
            for (int i = 0; i < p.length(); i++) s.items.add(new Chr(p.charAt(i), (f & CASE_INSENSITIVE) != 0));
            root = s;
        } else {
            Parser ps = new Parser(this, p, f);
            root = ps.alt();
            if (ps.i < p.length()) throw ps.error("Unmatched closing ')'");
        }
    }
    public static Pattern compile(String regex) { return new Pattern(regex, 0); }
    public static Pattern compile(String regex, int flags) { return new Pattern(regex, flags); }
    public String pattern() { return pattern; }
    public int flags() { return flags; }
    public String toString() { return pattern; }
    public Matcher matcher(CharSequence input) { return new Matcher(this, input); }
    public static boolean matches(String regex, CharSequence input) { return compile(regex).matcher(input).matches(); }
    public static String quote(String s) {
        int e = s.indexOf("\\E");
        if (e < 0) return "\\Q" + s + "\\E";
        StringBuilder sb = new StringBuilder("\\Q");
        int at = 0;
        while ((e = s.indexOf("\\E", at)) >= 0) { sb.append(s, at, e).append("\\E\\\\E\\Q"); at = e + 2; }
        return sb.append(s.substring(at)).append("\\E").toString();
    }
    public Predicate<String> asPredicate() { return s -> matcher(s).find(); }
    public Predicate<String> asMatchPredicate() { return s -> matcher(s).matches(); }
    public String[] split(CharSequence input) { return split(input, 0); }
    public String[] split(CharSequence input, int limit) {
        List<String> out = new ArrayList<>();
        Matcher m = matcher(input);
        int at = 0;
        while (m.find()) {
            if (limit > 0 && out.size() == limit - 1) break;
            if (m.end() == 0 && m.start() == 0) continue;       /* no empty leading piece for a zero-width match at 0 */
            out.add(input.subSequence(at, m.start()).toString());
            at = m.end();
        }
        if (at == 0 && out.isEmpty()) return new String[] { input.toString() };
        out.add(input.subSequence(at, input.length()).toString());
        if (limit == 0) while (!out.isEmpty() && out.get(out.size() - 1).isEmpty()) out.remove(out.size() - 1);
        return out.toArray(new String[0]);
    }
    public Stream<String> splitAsStream(CharSequence input) { return java.util.stream.Stream.of(split(input)); }

    /* ---- the parser ---- */
    static final class Parser {
        final Pattern p; final String s; int i, flags;
        Parser(Pattern p, String s, int f) { this.p = p; this.s = s; flags = f; }
        PatternSyntaxException error(String what) { return new PatternSyntaxException(what, s, i); }
        boolean ci() { return (flags & CASE_INSENSITIVE) != 0; }
        boolean more() { return i < s.length(); }
        char peek() { return s.charAt(i); }

        Node alt() {
            Alt a = new Alt();
            a.alts.add(seq());
            while (more() && peek() == '|') { i++; a.alts.add(seq()); }
            return a.alts.size() == 1 ? a.alts.get(0) : a;
        }
        Node seq() {
            Seq q = new Seq();
            while (more() && peek() != '|' && peek() != ')') {
                if ((flags & COMMENTS) != 0) {
                    char c = peek();
                    if (Character.isWhitespace(c)) { i++; continue; }
                    if (c == '#') { while (more() && peek() != '\n') i++; continue; }
                }
                if (peek() == '\\' && i + 1 < s.length() && s.charAt(i + 1) == 'Q') {
                    i += 2;
                    int e = s.indexOf("\\E", i);
                    String lit = e < 0 ? s.substring(i) : s.substring(i, e);
                    i = e < 0 ? s.length() : e + 2;
                    for (int k = 0; k < lit.length(); k++) {
                        Node ch = new Chr(lit.charAt(k), ci());
                        q.items.add(k == lit.length() - 1 ? quant(ch) : ch);   /* a quantifier takes the last char */
                    }
                    continue;
                }
                Node atom = atom();
                if (atom == null) continue;
                q.items.add(quant(atom));
            }
            return q;
        }
        Node quant(Node atom) {
            while (more()) {
                char c = peek();
                int mn, mx;
                if (c == '*') { mn = 0; mx = Integer.MAX_VALUE; i++; }
                else if (c == '+') { mn = 1; mx = Integer.MAX_VALUE; i++; }
                else if (c == '?') { mn = 0; mx = 1; i++; }
                else if (c == '{' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1))) {
                    int close = s.indexOf('}', i);
                    if (close < 0) throw error("Unclosed counted closure");
                    String body = s.substring(i + 1, close);
                    int comma = body.indexOf(',');
                    mn = Integer.parseInt(comma < 0 ? body : body.substring(0, comma));
                    mx = comma < 0 ? mn : comma == body.length() - 1 ? Integer.MAX_VALUE : Integer.parseInt(body.substring(comma + 1));
                    i = close + 1;
                } else return atom;
                boolean lazy = false;
                if (more() && peek() == '?') { lazy = true; i++; }
                else if (more() && peek() == '+') i++;
                atom = new Rep(atom, mn, mx, lazy);
            }
            return atom;
        }
        Node atom() {
            char c = s.charAt(i++);
            switch (c) {
                case '.': return new Any((flags & DOTALL) != 0);
                case '^': return new Assert('^', (flags & MULTILINE) != 0);
                case '$': return new Assert('$', (flags & MULTILINE) != 0);
                case '[': return cls();
                case '(': return group();
                case '\\': return escape(false, null);
                case '*': case '+': case '?': throw error("Dangling meta character '" + c + "'");
                default: return new Chr(c, ci());
            }
        }
        Node group() {
            int saved = flags;
            if (more() && peek() == '?') {
                i++;
                char k = s.charAt(i++);
                if (k == ':') { Node b = alt(); close(); flags = saved; return b; }
                if (k == '=' || k == '!') { Node b = alt(); close(); flags = saved; return new Look(b, true, k == '!', 0); }
                if (k == '<' && (peek() == '=' || peek() == '!')) {
                    boolean neg = s.charAt(i++) == '!';
                    Node b = alt(); close(); flags = saved;
                    int w = width(b);
                    if (w < 0) throw error("Look-behind group does not have an obvious maximum length");
                    return new Look(b, false, neg, w);
                }
                if (k == '<') {
                    int e = s.indexOf('>', i);
                    String name = s.substring(i, e);
                    i = e + 1;
                    int idx = ++p.groupCount;
                    p.names.put(name, idx);
                    Node b = alt(); close(); flags = saved;
                    return new Group(b, idx);
                }
                /* inline flags: (?imsx-imsx) or (?imsx-imsx:...) */
                i--;
                boolean on = true;
                int f = flags;
                while (more() && peek() != ')' && peek() != ':') {
                    char fc = s.charAt(i++);
                    int bit = fc == 'i' ? CASE_INSENSITIVE : fc == 'm' ? MULTILINE : fc == 's' ? DOTALL : fc == 'x' ? COMMENTS : fc == 'u' ? UNICODE_CASE : fc == 'd' ? UNIX_LINES : 0;
                    if (fc == '-') { on = false; continue; }
                    if (bit == 0) throw error("Unknown inline modifier");
                    f = on ? f | bit : f & ~bit;
                }
                if (more() && peek() == ')') { i++; flags = f; return null; }   /* applies to the rest */
                i++;
                flags = f;
                Node b = alt(); close(); flags = saved;
                return b;
            }
            int idx = ++p.groupCount;
            Node b = alt(); close(); flags = saved;
            return new Group(b, idx);
        }
        void close() { if (!more() || peek() != ')') throw error("Unclosed group"); i++; }
        int width(Node n) {
            if (n instanceof Chr || n instanceof Cls || n instanceof Any) return 1;
            if (n instanceof Assert || n instanceof Look) return 0;
            if (n instanceof Group g) return width(g.body);
            if (n instanceof Seq q) { int w = 0; for (Node x : q.items) { int k = width(x); if (k < 0) return -1; w += k; } return w; }
            if (n instanceof Alt a) { int w = -2; for (Node x : a.alts) { int k = width(x); if (k < 0 || (w != -2 && k != w)) return -1; w = k; } return w; }
            if (n instanceof Rep r && r.min == r.max) { int k = width(r.body); return k < 0 ? -1 : k * r.min; }
            return -1;
        }
        Node escape(boolean inClass, Cls into) {
            char c = s.charAt(i++);
            Cls k;
            switch (c) {
                case 'd': case 'D': k = new Cls(); k.ranges.add(new char[] { '0', '9' }); k.neg = c == 'D'; return k;
                case 'w': case 'W': k = new Cls(); k.ranges.add(new char[] { 'a', 'z' }); k.ranges.add(new char[] { 'A', 'Z' });
                    k.ranges.add(new char[] { '0', '9' }); k.ranges.add(new char[] { '_', '_' }); k.neg = c == 'W'; return k;
                case 's': case 'S': k = new Cls(); k.ranges.add(new char[] { '\t', '\r' }); k.ranges.add(new char[] { ' ', ' ' }); k.neg = c == 'S'; return k;
                case 'p': case 'P': {
                    String name;
                    if (more() && peek() == '{') { int e = s.indexOf('}', i); name = s.substring(i + 1, e); i = e + 1; }
                    else name = String.valueOf(s.charAt(i++));
                    k = posix(name);
                    k.neg = c == 'P';
                    return k;
                }
                case 't': return new Chr('\t', false);
                case 'n': return new Chr('\n', false);
                case 'r': return new Chr('\r', false);
                case 'f': return new Chr('\f', false);
                case 'e': return new Chr((char) 27, false);
                case '0': { int v = 0; while (more() && peek() >= '0' && peek() <= '7') v = v * 8 + (s.charAt(i++) - '0'); return new Chr((char) v, ci()); }
                case 'x': {
                    int v;
                    if (peek() == '{') { int e = s.indexOf('}', i); v = Integer.parseInt(s.substring(i + 1, e), 16); i = e + 1; }
                    else { v = Integer.parseInt(s.substring(i, i + 2), 16); i += 2; }
                    return new Chr((char) v, ci());
                }
                case 'u': { int v = Integer.parseInt(s.substring(i, i + 4), 16); i += 4; return new Chr((char) v, ci()); }
                default: break;
            }
            if (!inClass) {
                if (c == 'b' || c == 'B' || c == 'A' || c == 'z' || c == 'Z' || c == 'G') return new Assert(c, false);
                if (c >= '1' && c <= '9') {
                    int v = c - '0';
                    while (more() && Character.isDigit(peek()) && v * 10 + (peek() - '0') <= p.groupCount) v = v * 10 + (s.charAt(i++) - '0');
                    return new BackRef(v, ci());
                }
                if (c == 'k') {
                    int e = s.indexOf('>', i);
                    String name = s.substring(i + 1, e);
                    i = e + 1;
                    Integer idx = p.names.get(name);
                    if (idx == null) throw error("named capturing group <" + name + "> does not exist");
                    return new BackRef(idx, ci());
                }
            }
            if (Character.isLetterOrDigit(c)) throw error("Illegal/unsupported escape sequence");
            return new Chr(c, ci());
        }
        Cls posix(String name) {
            Cls k = new Cls();
            switch (name) {
                case "Lower": case "javaLowerCase": case "Ll": k.ranges.add(new char[] { 'a', 'z' }); break;
                case "Upper": case "javaUpperCase": case "Lu": k.ranges.add(new char[] { 'A', 'Z' }); break;
                case "Alpha": case "L": case "IsAlphabetic": k.ranges.add(new char[] { 'a', 'z' }); k.ranges.add(new char[] { 'A', 'Z' }); break;
                case "Digit": case "Nd": case "IsDigit": k.ranges.add(new char[] { '0', '9' }); break;
                case "Alnum": k.ranges.add(new char[] { 'a', 'z' }); k.ranges.add(new char[] { 'A', 'Z' }); k.ranges.add(new char[] { '0', '9' }); break;
                case "Punct": k.ranges.add(new char[] { '!', '/' }); k.ranges.add(new char[] { ':', '@' }); k.ranges.add(new char[] { '[', '`' }); k.ranges.add(new char[] { '{', '~' }); break;
                case "Space": case "javaWhitespace": k.ranges.add(new char[] { '\t', '\r' }); k.ranges.add(new char[] { ' ', ' ' }); break;
                case "XDigit": k.ranges.add(new char[] { '0', '9' }); k.ranges.add(new char[] { 'a', 'f' }); k.ranges.add(new char[] { 'A', 'F' }); break;
                case "ASCII": k.ranges.add(new char[] { 0, 127 }); break;
                case "Print": case "Graph": k.ranges.add(new char[] { name.equals("Print") ? ' ' : '!', '~' }); break;
                case "Cntrl": k.ranges.add(new char[] { 0, 31 }); k.ranges.add(new char[] { 127, 127 }); break;
                case "Blank": k.ranges.add(new char[] { ' ', ' ' }); k.ranges.add(new char[] { '\t', '\t' }); break;
                default: throw error("Unknown character property name {" + name + "}");
            }
            return k;
        }
        Cls cls() {
            Cls k = new Cls();
            k.ci = ci();
            if (more() && peek() == '^') { k.neg = true; i++; }
            boolean first = true;
            while (more() && (peek() != ']' || first)) {
                first = false;
                char c = s.charAt(i++);
                if (c == '[') { Cls sub = cls(); k.subs.add(sub); continue; }
                if (c == '&' && more() && peek() == '&') {    /* intersection: [a-z&&[^aeiou]] */
                    i++;
                    Cls right = new Cls();
                    if (more() && peek() == '[') { i++; right = cls(); }
                    else { while (more() && peek() != ']') { char d = s.charAt(i++); right.ranges.add(new char[] { d, d }); } }
                    final Cls rightF = right;
                    Cls left = new Cls();
                    left.ranges.addAll(k.ranges); left.subs.addAll(k.subs);
                    Cls both = new Cls() {
                        boolean has(char ch) { return left.has(ch) && rightF.has(ch); }
                    };
                    k.ranges.clear(); k.subs.clear(); k.subs.add(both);
                    continue;
                }
                char lo = c;
                if (c == '\\') {
                    Node e = escape(true, k);
                    if (e instanceof Cls sub) { k.subs.add(sub); continue; }
                    lo = ((Chr) e).c;
                }
                if (more() && peek() == '-' && i + 1 < s.length() && s.charAt(i + 1) != ']') {
                    i++;
                    char hi = s.charAt(i++);
                    if (hi == '\\') hi = ((Chr) escape(true, k)).c;
                    k.ranges.add(new char[] { lo, hi });
                } else k.ranges.add(new char[] { lo, lo });
            }
            if (!more()) throw error("Unclosed character class");
            i++;
            return k;
        }
    }
}
