/*
 * regex.c -- a small backtracking regex engine for String.split, replaceAll,
 * replaceFirst and matches: literals, escapes (\s \S \d \D \w \W and escaped
 * metacharacters), ., [...] classes with ranges and negation, (...) and (?:...)
 * groups, |, quantifiers * + ? {n} {n,} {n,m} (greedy or lazy), ^ and $.
 * Our own code. ponytail: no backreferences, lookaround, named groups or
 * flags; replaceAll treats $ and \ in the replacement literally except $0..$9
 * (whole match only for $0; groups aren't captured).
 */
#include "jvm/runtime.h"
#include <stdio.h>

enum { R_CHAR, R_ANY, R_CLASS, R_GROUP, R_BOL, R_EOL };

typedef struct rnode rnode;
typedef struct rseq { rnode **items; int n, cap; } rseq;
struct rnode {
    int kind;
    jchar c;
    int neg;                       /* class */
    jchar (*ranges)[2]; int nr;    /* class ranges (inclusive) */
    rseq *alts; int nalts;         /* group */
    int min, max, lazy;            /* quantifier; max -1 = unbounded */
};

typedef struct { const jchar *p; int n, i; const char *err; } rparser;

static void seq_add(rseq *s, rnode *x) {
    if (s->n == s->cap) { s->cap = s->cap ? s->cap * 2 : 8; s->items = realloc(s->items, sizeof(rnode *) * (size_t)s->cap); }
    s->items[s->n++] = x;
}
static rnode *node(int kind) { rnode *x = calloc(1, sizeof *x); x->kind = kind; x->min = x->max = 1; return x; }
static void add_range(rnode *x, jchar a, jchar b) {
    x->ranges = realloc(x->ranges, sizeof(*x->ranges) * (size_t)(x->nr + 1));
    x->ranges[x->nr][0] = a; x->ranges[x->nr][1] = b; x->nr++;
}
/* \s \d \w into a class node (neg for the capitals) */
static int class_escape(rnode *x, jchar e) {
    switch (e) {
    case 's': case 'S': add_range(x, ' ', ' '); add_range(x, 9, 13); return 1;
    case 'd': case 'D': add_range(x, '0', '9'); return 1;
    case 'w': case 'W': add_range(x, 'a', 'z'); add_range(x, 'A', 'Z'); add_range(x, '0', '9'); add_range(x, '_', '_'); return 1;
    }
    return 0;
}
static jchar plain_escape(jchar e) {
    switch (e) { case 't': return 9; case 'n': return 10; case 'r': return 13; case 'f': return 12; case '0': return 0; }
    return e;
}

static rseq *parse_alt(rparser *P);

static rnode *parse_atom(rparser *P) {
    jchar c = P->p[P->i++];
    rnode *x;
    switch (c) {
    case '.': return node(R_ANY);
    case '^': return node(R_BOL);
    case '$': return node(R_EOL);
    case '(':
        if (P->i + 1 < P->n && P->p[P->i] == '?' && P->p[P->i + 1] == ':') P->i += 2;
        else if (P->i < P->n && P->p[P->i] == '?') { P->err = "lookaround/flags"; return 0; }
        x = node(R_GROUP);
        for (;;) {
            rseq *s = parse_alt(P);
            x->alts = realloc(x->alts, sizeof(rseq) * (size_t)(x->nalts + 1));
            x->alts[x->nalts++] = *s;
            free(s);
            if (P->i < P->n && P->p[P->i] == '|') { P->i++; continue; }
            break;
        }
        if (P->i >= P->n || P->p[P->i] != ')') { P->err = "unclosed group"; return 0; }
        P->i++;
        return x;
    case '[':
        x = node(R_CLASS);
        if (P->i < P->n && P->p[P->i] == '^') { x->neg = 1; P->i++; }
        for (int first = 1; P->i < P->n && (P->p[P->i] != ']' || first); first = 0) {
            jchar a = P->p[P->i++];
            if (a == '\\' && P->i < P->n) {
                jchar e = P->p[P->i++];
                if (class_escape(x, e)) {
                    if (e == 'S' || e == 'D' || e == 'W') { P->err = "negated escape in class"; return 0; }
                    continue;
                }
                a = plain_escape(e);
            }
            jchar b = a;
            if (P->i + 1 < P->n && P->p[P->i] == '-' && P->p[P->i + 1] != ']') {
                P->i++;
                b = P->p[P->i++];
                if (b == '\\' && P->i < P->n) b = plain_escape(P->p[P->i++]);
            }
            add_range(x, a, b);
        }
        if (P->i >= P->n) { P->err = "unclosed class"; return 0; }
        P->i++;
        return x;
    case '\\':
        if (P->i >= P->n) { P->err = "trailing backslash"; return 0; }
        c = P->p[P->i++];
        x = node(R_CLASS);
        if (class_escape(x, c)) { x->neg = (c == 'S' || c == 'D' || c == 'W'); return x; }
        free(x);
        if (c >= '1' && c <= '9') { P->err = "backreference"; return 0; }
        x = node(R_CHAR); x->c = plain_escape(c); return x;
    default:
        x = node(R_CHAR); x->c = c; return x;
    }
}

static int read_int(rparser *P, int *v) {
    int got = 0; *v = 0;
    while (P->i < P->n && P->p[P->i] >= '0' && P->p[P->i] <= '9') { *v = *v * 10 + (P->p[P->i++] - '0'); got = 1; }
    return got;
}

static rseq *parse_alt(rparser *P) {
    rseq *s = calloc(1, sizeof *s);
    while (P->i < P->n && P->p[P->i] != '|' && P->p[P->i] != ')' && !P->err) {
        rnode *x = parse_atom(P);
        if (!x) break;
        if (P->i < P->n) {
            jchar q = P->p[P->i];
            if (q == '*' || q == '+' || q == '?') {
                P->i++;
                x->min = q == '+' ? 1 : 0;
                x->max = q == '?' ? 1 : -1;
            } else if (q == '{') {
                int save = P->i, a, b;
                P->i++;
                if (read_int(P, &a)) {
                    b = a;
                    if (P->i < P->n && P->p[P->i] == ',') { P->i++; if (!read_int(P, &b)) b = -1; }
                    if (P->i < P->n && P->p[P->i] == '}') { P->i++; x->min = a; x->max = b; }
                    else P->i = save;
                } else P->i = save;
            }
            if (x->min != 1 || x->max != 1) {
                if (P->i < P->n && P->p[P->i] == '?') { x->lazy = 1; P->i++; }
                else if (P->i < P->n && P->p[P->i] == '+') P->i++;      /* possessive: treated as greedy */
            }
        }
        seq_add(s, x);
    }
    return s;
}

/* ---- matching: continuation frames ---------------------------------------- */
typedef struct frame {
    int is_rep;
    const rseq *seq; int idx;            /* SEQ: continue at seq[idx] */
    const rnode *rep; int count, last;   /* REP: count iterations done, last start pos */
    const struct frame *next;
} frame;

typedef struct { const jchar *s; int n; } rinput;

static int match(const rinput *in, const frame *f, int pos);

static int atom1(const rinput *in, const rnode *x, int pos) {   /* single-char atoms */
    if (pos >= in->n) return 0;
    jchar c = in->s[pos];
    if (x->kind == R_CHAR) return c == x->c;
    if (x->kind == R_ANY) return c != '\n';
    int hit = 0;
    for (int r = 0; r < x->nr && !hit; r++) hit = c >= x->ranges[r][0] && c <= x->ranges[r][1];
    return hit != x->neg;
}

/* one occurrence of x at pos, then the continuation k */
static int once(const rinput *in, const rnode *x, int pos, const frame *k) {
    switch (x->kind) {
    case R_BOL: return pos == 0 ? match(in, k, pos) : -1;
    case R_EOL: return pos == in->n ? match(in, k, pos) : -1;
    case R_GROUP:
        for (int a = 0; a < x->nalts; a++) {
            frame f = { 0, &x->alts[a], 0, 0, 0, 0, k };
            int r = match(in, &f, pos);
            if (r >= 0) return r;
        }
        return -1;
    default:
        return atom1(in, x, pos) ? match(in, k, pos + 1) : -1;
    }
}

static int rep(const rinput *in, const rnode *x, int count, int last, int pos, const frame *k) {
    int can_more = (x->max < 0 || count < x->max) && !(count > x->min && pos == last);
    frame again = { 1, 0, 0, x, count + 1, pos, k };
    if (count < x->min) return once(in, x, pos, &again);
    if (x->lazy) {
        int r = match(in, k, pos);
        if (r >= 0 || !can_more) return r;
        return once(in, x, pos, &again);
    }
    if (can_more) {
        int r = once(in, x, pos, &again);
        if (r >= 0) return r;
    }
    return match(in, k, pos);
}

static int match(const rinput *in, const frame *f, int pos) {
    if (!f) return pos;
    if (f->is_rep) return rep(in, f->rep, f->count, f->last, pos, f->next);
    if (f->idx == f->seq->n) return match(in, f->next, pos);
    const rnode *x = f->seq->items[f->idx];
    frame rest = { 0, f->seq, f->idx + 1, 0, 0, 0, f->next };
    if (x->min == 1 && x->max == 1) return once(in, x, pos, &rest);
    return rep(in, x, 0, -1, pos, &rest);
}

typedef struct jre { rseq top; } jre;

/* compile; NULL with a fatal message on an unsupported pattern */
static jre *compile(jref pat) {
    StringObj *p = (StringObj *)pat;
    rparser P = { p->chars, p->length, 0, 0 };
    rnode *g = node(R_GROUP);
    for (;;) {
        rseq *s = parse_alt(&P);
        g->alts = realloc(g->alts, sizeof(rseq) * (size_t)(g->nalts + 1));
        g->alts[g->nalts++] = *s;
        free(s);
        if (P.i < P.n && P.p[P.i] == '|') { P.i++; continue; }
        break;
    }
    if (!P.err && P.i != P.n) P.err = "unbalanced )";
    if (P.err) {
        char *c = j_string_to_cstr(pat);
        char m[300];
        snprintf(m, sizeof m, "regex not supported (%s): %s", P.err, c);
        free(c);
        j_fatal(m);
    }
    jre *re = calloc(1, sizeof *re);
    seq_add(&re->top, g);
    return re;   /* ponytail: patterns are never freed (a cache would reuse them) */
}

/* leftmost match at or after start: 1 and [*ms, *me) if found */
static int search(jre *re, const jchar *s, int n, int start, int *ms, int *me) {
    rinput in = { s, n };
    for (int p = start; p <= n; p++) {
        frame f = { 0, &re->top, 0, 0, 0, 0, 0 };
        int e = match(&in, &f, p);
        if (e >= 0) { *ms = p; *me = e; return 1; }
    }
    return 0;
}

/* ---- String methods ---------------------------------------------------------- */
jref m_java_lang_String__split__Ljava_lang_StringI__aLjava_lang_String(jref t, jref regex, jint limit) {
    StringObj *s = (StringObj *)t;
    jre *re = compile(regex);
    jref partsarr = j_anewarray(&CLASS_java_lang_String, s->length + 2);   /* a heap array, so the GC sees the parts */
    jref *parts = (jref *)J_ARRDATA(partsarr);
    int n = 0, at = 0, from = 0, ms, me;
    while ((limit <= 0 || n < limit - 1) && from <= s->length && search(re, s->chars, s->length, from, &ms, &me)) {
        if (me == ms) {                        /* zero-length match */
            if (ms >= s->length) break;
            if (ms == 0) { from = 1; continue; }
        }
        parts[n++] = j_string_from_chars(s->chars + at, ms - at);
        at = me;
        from = me > ms ? me : me + 1;
    }
    parts[n++] = j_string_from_chars(s->chars + at, s->length - at);
    if (limit == 0) while (n > 0 && ((StringObj *)parts[n - 1])->length == 0) n--;
    if (n == 0 && s->length == 0) parts[n++] = t;
    jref a = j_anewarray(&CLASS_java_lang_String, n);
    for (int k = 0; k < n; k++) *j_aref(a, k) = parts[k];
    (void)partsarr;
    return a;
}
jref m_java_lang_String__split__Ljava_lang_String__aLjava_lang_String(jref t, jref regex) {
    return m_java_lang_String__split__Ljava_lang_StringI__aLjava_lang_String(t, regex, 0);
}

static jref replace_re(jref t, jref regex, jref rep, int all) {
    StringObj *s = (StringObj *)t, *r = (StringObj *)rep;
    jre *re = compile(regex);
    jref sb = j_cat_begin();
    int at = 0, from = 0, ms, me;
    while (from <= s->length && search(re, s->chars, s->length, from, &ms, &me)) {
        j_cat_str(sb, j_string_from_chars(s->chars + at, ms - at));
        for (jint i = 0; i < r->length; i++) {
            jchar c = r->chars[i];
            if (c == '\\' && i + 1 < r->length) { j_cat_C(sb, r->chars[++i]); continue; }
            if (c == '$' && i + 1 < r->length && r->chars[i + 1] == '0') {
                j_cat_str(sb, j_string_from_chars(s->chars + ms, me - ms)); i++; continue;
            }
            j_cat_C(sb, c);
        }
        at = me;
        if (me == ms) {
            if (ms < s->length) j_cat_C(sb, s->chars[ms]);
            at = ms + 1;
            from = ms + 1;
        } else from = me;
        if (!all) break;
    }
    if (at < s->length) j_cat_str(sb, j_string_from_chars(s->chars + at, s->length - at));
    return j_cat_end(sb);
}
jref m_java_lang_String__replaceAll__Ljava_lang_StringLjava_lang_String__Ljava_lang_String(jref t, jref re, jref rep) {
    return replace_re(t, re, rep, 1);
}
jref m_java_lang_String__replaceFirst__Ljava_lang_StringLjava_lang_String__Ljava_lang_String(jref t, jref re, jref rep) {
    return replace_re(t, re, rep, 0);
}
jint m_java_lang_String__matches__Ljava_lang_String__Z(jref t, jref regex) {
    StringObj *s = (StringObj *)t;
    jre *re = compile(regex);
    rinput in = { s->chars, s->length };
    frame f = { 0, &re->top, 0, 0, 0, 0, 0 };
    /* whole-string: require the end; try the alternatives through backtracking */
    rnode eol = { R_EOL, 0, 0, 0, 0, 0, 0, 1, 1, 0 };
    rnode *items[1] = { &eol };
    rseq tail = { items, 1, 1 };
    frame end = { 0, &tail, 0, 0, 0, 0, 0 };
    f.next = &end;
    return match(&in, &f, 0) >= 0;
}
