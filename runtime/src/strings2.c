/*
 * strings2.c -- more of java.lang.String, StringBuilder and Character: the
 * searching, comparing, splitting and conversion methods Kahlua and its
 * callers use.
 */
#include "jvm/runtime.h"
#include <stdio.h>
#include <ctype.h>

#define S(o) ((StringObj *)(o))

static jint index_of(StringObj *s, StringObj *t, jint from) {
    if (from < 0) from = 0;
    for (jint i = from; i + t->length <= s->length; i++)
        if (memcmp(s->chars + i, t->chars, (size_t)t->length * 2) == 0) return i;
    return -1;
}
static jint last_index_of(StringObj *s, StringObj *t, jint from) {
    if (from > s->length - t->length) from = s->length - t->length;
    for (jint i = from; i >= 0; i--)
        if (memcmp(s->chars + i, t->chars, (size_t)t->length * 2) == 0) return i;
    return -1;
}
static jref as_string(jref cs) {     /* CharSequence -> String */
    if (!cs || cs->cls == &CLASS_java_lang_String) return cs;
    return j_to_string(cs);
}
static jchar lower(jchar c) { return (c >= 'A' && c <= 'Z') ? c + 32 : c; }
static jchar upper(jchar c) { return (c >= 'a' && c <= 'z') ? c - 32 : c; }

jint m_java_lang_String__indexOf__Ljava_lang_String__I(jref t, jref s) { return index_of(S(t), S(s), 0); }
jint m_java_lang_String__indexOf__Ljava_lang_StringI__I(jref t, jref s, jint from) { return index_of(S(t), S(s), from); }
jint m_java_lang_String__lastIndexOf__Ljava_lang_String__I(jref t, jref s) { return last_index_of(S(t), S(s), S(t)->length); }
jint m_java_lang_String__lastIndexOf__II__I(jref t, jint ch, jint from) {
    StringObj *s = S(t);
    if (from >= s->length) from = s->length - 1;
    for (jint i = from; i >= 0; i--) if (s->chars[i] == (jchar)ch) return i;
    return -1;
}
jint m_java_lang_String__contains__Ljava_lang_CharSequence__Z(jref t, jref cs) {
    jref s = as_string(cs);
    if (!s) { j_throw_npe(); return 0; }
    return index_of(S(t), S(s), 0) >= 0;
}
jint m_java_lang_String__endsWith__Ljava_lang_String__Z(jref t, jref p) {
    StringObj *s = S(t), *q = S(p);
    if (q->length > s->length) return 0;
    return memcmp(s->chars + s->length - q->length, q->chars, (size_t)q->length * 2) == 0;
}
jint m_java_lang_String__startsWith__Ljava_lang_StringI__Z(jref t, jref p, jint off) {
    StringObj *s = S(t), *q = S(p);
    if (off < 0 || off + q->length > s->length) return 0;
    return memcmp(s->chars + off, q->chars, (size_t)q->length * 2) == 0;
}
jint m_java_lang_String__equalsIgnoreCase__Ljava_lang_String__Z(jref t, jref o) {
    if (!o) return 0;
    StringObj *a = S(t), *b = S(o);
    if (a->length != b->length) return 0;
    for (jint i = 0; i < a->length; i++) if (lower(a->chars[i]) != lower(b->chars[i])) return 0;
    return 1;
}
jint m_java_lang_String__compareToIgnoreCase__Ljava_lang_String__I(jref t, jref o) {
    StringObj *a = S(t), *b = S(o);
    jint n = a->length < b->length ? a->length : b->length;
    for (jint i = 0; i < n; i++) {
        jint d = (jint)lower(upper(a->chars[i])) - (jint)lower(upper(b->chars[i]));
        if (d) return d;
    }
    return a->length - b->length;
}
jint m_java_lang_String__compareTo__Ljava_lang_Object__I(jref t, jref o) {
    jint m_java_lang_String__compareTo__Ljava_lang_String__I(jref, jref);
    return m_java_lang_String__compareTo__Ljava_lang_String__I(t, o);
}
jref m_java_lang_String__replace__Ljava_lang_CharSequenceLjava_lang_CharSequence__Ljava_lang_String(jref t, jref a, jref b) {
    StringObj *s = S(t), *x = S(as_string(a)), *y = S(as_string(b));
    jref sb = j_cat_begin();
    jint i = 0;
    if (x->length == 0) {
        for (jint k = 0; k < s->length; k++) { j_cat_str(sb, (jref)y); j_cat_C(sb, s->chars[k]); }
        j_cat_str(sb, (jref)y);
        return j_cat_end(sb);
    }
    for (;;) {
        jint j = index_of(s, x, i);
        if (j < 0) break;
        j_cat_str(sb, j_string_from_chars(s->chars + i, j - i));
        j_cat_str(sb, (jref)y);
        i = j + x->length;
    }
    j_cat_str(sb, j_string_from_chars(s->chars + i, s->length - i));
    return j_cat_end(sb);
}

/* split, replaceAll, replaceFirst, matches: regex.c */
jref m_java_lang_String__toCharArray____aC(jref t) {
    jref a = j_newarray(J_AT_C, S(t)->length);
    memcpy(J_ARRDATA(a), S(t)->chars, (size_t)S(t)->length * 2);
    return a;
}
void m_java_lang_String__getChars__IIaCI__V(jref t, jint b, jint e, jref dst, jint at) {
    if (!dst) { j_throw_npe(); return; }
    if (b < 0 || e > S(t)->length || b > e) {
        j_throw_class(&CLASS_java_lang_StringIndexOutOfBoundsException, "getChars");
        return;
    }
    if (at < 0 || at > ((ArrayObj *)dst)->length - (e - b)) {
        j_throw_class(&CLASS_java_lang_ArrayIndexOutOfBoundsException, "getChars");
        return;
    }
    memcpy((uint16_t *)J_ARRDATA(dst) + at, S(t)->chars + b, (size_t)(e - b) * 2);
}
jref m_java_lang_String__getBytes____aB(jref t) {
    char *u = j_string_to_cstr(t);
    jint n = (jint)strlen(u);
    jref a = j_newarray(J_AT_B, n);
    memcpy(J_ARRDATA(a), u, (size_t)n);
    free(u);
    return a;
}
jref m_java_lang_String__getBytes__Ljava_nio_charset_Charset__aB(jref t, jref cs) { (void)cs; return m_java_lang_String__getBytes____aB(t); }
jref m_java_lang_String__getBytes__Ljava_lang_String__aB(jref t, jref cs) { (void)cs; return m_java_lang_String__getBytes____aB(t); }
/* ponytail: no intern table; equal literals are already one object per site */
jref m_java_lang_String__intern____Ljava_lang_String(jref t) { return t; }
jref m_java_lang_String__stripTrailing____Ljava_lang_String(jref t) {
    StringObj *s = S(t);
    jint e = s->length;
    while (e > 0 && (s->chars[e - 1] == ' ' || (s->chars[e - 1] >= 9 && s->chars[e - 1] <= 13))) e--;
    return e == s->length ? t : j_string_from_chars(s->chars, e);
}
jint m_java_lang_String__isBlank____Z(jref t) {
    StringObj *s = S(t);
    for (jint i = 0; i < s->length; i++) if (s->chars[i] > ' ') return 0;
    return 1;
}
jref m_java_lang_String__valueOf__aC__Ljava_lang_String(jref a) {
    return j_string_from_chars((jchar *)J_ARRDATA(a), ((ArrayObj *)a)->length);
}
jref m_java_lang_String__valueOf__aCII__Ljava_lang_String(jref a, jint off, jint n) {
    return j_string_from_chars((jchar *)J_ARRDATA(a) + off, n);
}
jref m_java_lang_String__copyValueOf__aC__Ljava_lang_String(jref a) { return m_java_lang_String__valueOf__aC__Ljava_lang_String(a); }
jref m_java_lang_String__join__Ljava_lang_CharSequenceaLjava_lang_CharSequence__Ljava_lang_String(jref sep, jref arr) {
    ArrayObj *a = (ArrayObj *)arr;
    jref sb = j_cat_begin();
    for (jint i = 0; i < a->length; i++) {
        if (i) j_cat_str(sb, as_string(sep));
        j_cat_str(sb, as_string(((jref *)J_ARRDATA(a))[i]));
    }
    return j_cat_end(sb);
}
jint m_java_lang_String__codePointAt__I__I(jref t, jint i) {
    jint m_java_lang_String__charAt__I__C(jref, jint);
    return m_java_lang_String__charAt__I__C(t, i);
}
jref m_java_lang_String__subSequence__II__Ljava_lang_CharSequence(jref t, jint b, jint e) {
    jref m_java_lang_String__substring__II__Ljava_lang_String(jref, jint, jint);
    return m_java_lang_String__substring__II__Ljava_lang_String(t, b, e);
}
jref m_java_lang_String__strip____Ljava_lang_String(jref t) {
    jref m_java_lang_String__trim____Ljava_lang_String(jref);
    return m_java_lang_String__trim____Ljava_lang_String(t);
}
jref m_java_lang_String__repeat__I__Ljava_lang_String(jref t, jint n) {
    jref sb = j_cat_begin();
    for (jint i = 0; i < n; i++) j_cat_str(sb, t);
    return j_cat_end(sb);
}

/* ---- StringBuilder / StringBuffer extras ------------------------------------ */
#define B(o) ((StringBufferObj *)(o))
static jref sb_delete(jref t, jint start, jint end) {
    StringBufferObj *b = B(t);
    if (end > b->length) end = b->length;
    if (start < 0 || start > end) {
        j_throw_class(&CLASS_java_lang_StringIndexOutOfBoundsException, "delete");
        return 0;
    }
    memmove(b->chars + start, b->chars + end, (size_t)(b->length - end) * 2);
    b->length -= end - start;
    return t;
}
static jref sb_reverse(jref t) {
    StringBufferObj *b = B(t);
    for (jint i = 0, j = b->length - 1; i < j; i++, j--) { jchar c = b->chars[i]; b->chars[i] = b->chars[j]; b->chars[j] = c; }
    return t;
}
static jref sb_append_cs(jref t, jref cs) {
    jref s = j_to_string(cs);
    if (!J_EXC) j_cat_str(t, cs ? s : 0);
    return t;
}
static jref sb_append_range(jref t, jref cs, jint b, jint e) {
    jref s = cs ? j_to_string(cs) : j_strlit("null");
    if (J_EXC) return t;
    j_cat_str(t, j_string_from_chars(S(s)->chars + b, e - b));
    return t;
}
static jref sb_substring(jref t, jint b, jint e) { return j_string_from_chars(B(t)->chars + b, e - b); }
static jint sb_index_of(jref t, jref s) {
    StringObj tmp = { { &CLASS_java_lang_String }, B(t)->length, B(t)->chars, 0 };
    return index_of(&tmp, S(s), 0);
}
#define SB_MORE(C)                                                                                 \
jref m_java_lang_##C##__delete__II__Ljava_lang_##C(jref t, jint s, jint e) { return sb_delete(t, s, e); } \
jref m_java_lang_##C##__reverse____Ljava_lang_##C(jref t) { return sb_reverse(t); }                 \
jint m_java_lang_##C##__isEmpty____Z(jref t) { return B(t)->length == 0; }                           \
jref m_java_lang_##C##__append__Ljava_lang_CharSequence__Ljava_lang_##C(jref t, jref cs) { return sb_append_cs(t, cs); } \
jref m_java_lang_##C##__append__Ljava_lang_CharSequenceII__Ljava_lang_##C(jref t, jref cs, jint b, jint e) { return sb_append_range(t, cs, b, e); } \
jref m_java_lang_##C##__substring__II__Ljava_lang_String(jref t, jint b, jint e) { return sb_substring(t, b, e); } \
jref m_java_lang_##C##__substring__I__Ljava_lang_String(jref t, jint b) { return sb_substring(t, b, B(t)->length); } \
jint m_java_lang_##C##__indexOf__Ljava_lang_String__I(jref t, jref s) { return sb_index_of(t, s); }
SB_MORE(StringBuilder)
SB_MORE(StringBuffer)

/* ---- Character ------------------------------------------------------------- */
jint m_java_lang_Character__isDigit__C__Z(jint c) { return c >= '0' && c <= '9'; }
jint m_java_lang_Character__isLetter__C__Z(jint c) { return (c < 128 && isalpha(c)) || c >= 0xC0; }
jint m_java_lang_Character__isLetterOrDigit__C__Z(jint c) { return (c < 128 && isalnum(c)) || c >= 0xC0; }
jint m_java_lang_Character__isLowerCase__C__Z(jint c) { return c >= 'a' && c <= 'z'; }
jint m_java_lang_Character__isUpperCase__C__Z(jint c) { return c >= 'A' && c <= 'Z'; }
jint m_java_lang_Character__isWhitespace__C__Z(jint c) { return c == ' ' || (c >= 9 && c <= 13) || (c >= 0x1C && c <= 0x1F); }
jint m_java_lang_Character__isSpaceChar__C__Z(jint c) { return c == ' ' || c == 0xA0; }
jint m_java_lang_Character__toLowerCase__C__C(jint c) { return lower((jchar)c); }
jint m_java_lang_Character__toUpperCase__C__C(jint c) { return upper((jchar)c); }
jint m_java_lang_Character__toLowerCase__I__I(jint c) { return c < 0x10000 ? lower((jchar)c) : c; }
jint m_java_lang_Character__toUpperCase__I__I(jint c) { return c < 0x10000 ? upper((jchar)c) : c; }
jint m_java_lang_Character__digit__CI__I(jint c, jint radix) {
    int v = c >= '0' && c <= '9' ? c - '0' : c >= 'a' && c <= 'z' ? c - 'a' + 10 : c >= 'A' && c <= 'Z' ? c - 'A' + 10 : 99;
    return v < radix ? v : -1;
}
jref m_java_lang_Character__toString__C__Ljava_lang_String(jint c) { jchar ch = (jchar)c; return j_string_from_chars(&ch, 1); }

/* byte[] constructors with a Charset: always UTF-8 */
void m_java_lang_String___init___aBII__V(jref t, jref a, jint off, jint len);
void m_java_lang_String___init___aBIILjava_nio_charset_Charset__V(jref t, jref a, jint off, jint len, jref cs) {
    (void)cs; m_java_lang_String___init___aBII__V(t, a, off, len);
}
void m_java_lang_String___init___aBLjava_nio_charset_Charset__V(jref t, jref a, jref cs) {
    (void)cs; m_java_lang_String___init___aBII__V(t, a, 0, ((ArrayObj *)a)->length);
}
void m_java_lang_String___init___aB__V(jref t, jref a) {
    m_java_lang_String___init___aBII__V(t, a, 0, ((ArrayObj *)a)->length);
}

/* ---- String / StringBuilder, round 6 ------------------------------------------- */
extern const jclass CLASS_java_lang_IndexOutOfBoundsException;
/* the deprecated box constructors */
void m_java_lang_Long___init___J__V(jref t, jlong v) { ((BoxObj *)t)->v.j = v; }
void m_java_lang_Float___init___F__V(jref t, jfloat v) { ((BoxObj *)t)->v.f = v; }
void m_java_lang_Double___init___D__V(jref t, jdouble v) { ((BoxObj *)t)->v.d = v; }
void m_java_lang_Short___init___S__V(jref t, jint v) { ((BoxObj *)t)->v.i = (int16_t)v; }
void m_java_lang_Byte___init___B__V(jref t, jint v) { ((BoxObj *)t)->v.i = (int8_t)v; }
void m_java_lang_Boolean___init___Z__V(jref t, jint v) { ((BoxObj *)t)->v.i = v != 0; }
void m_java_lang_Character___init___C__V(jref t, jint v) { ((BoxObj *)t)->v.i = v & 0xffff; }
/* the deprecated String(byte[] ascii, int hibyte, int offset, int count) */
void m_java_lang_String___init___aBIII__V(jref t, jref a, jint hi, jint off, jint len) {
    if (!a) { j_throw_npe(); return; }
    if (off < 0 || len < 0 || off > ((ArrayObj *)a)->length - len) { j_throw_class(&CLASS_java_lang_StringIndexOutOfBoundsException, "String"); return; }
    jchar *c = (jchar *)malloc((size_t)(len ? len : 1) * 2);
    const uint8_t *b = (const uint8_t *)J_ARRDATA(a) + off;
    for (jint i = 0; i < len; i++) c[i] = (jchar)(((hi & 0xff) << 8) | b[i]);
    jref s = j_string_from_chars(c, len);
    free(c);
    S(t)->length = S(s)->length;
    S(t)->chars = S(s)->chars;
    S(t)->hash = 0;
}
jint m_java_lang_String__contentEquals__Ljava_lang_CharSequence__Z(jref t, jref cs) {
    if (!cs) { j_throw_npe(); return 0; }
    jref s = as_string(cs);
    if (J_EXC) return 0;
    return S(s)->length == S(t)->length && memcmp(S(s)->chars, S(t)->chars, (size_t)S(t)->length * 2) == 0;
}
jint m_java_lang_String__regionMatches__ZILjava_lang_StringII__Z(jref t, jint ic, jint to, jref other, jint oo, jint len) {
    if (!other) { j_throw_npe(); return 0; }
    StringObj *a = S(t), *b = S(other);
    if (to < 0 || oo < 0 || (jlong)to > (jlong)a->length - len || (jlong)oo > (jlong)b->length - len) return 0;
    for (jint i = 0; i < len; i++) {
        jchar x = a->chars[to + i], y = b->chars[oo + i];
        if (x == y) continue;
        if (!ic || (upper(x) != upper(y) && lower(upper(x)) != lower(upper(y)))) return 0;
    }
    return 1;
}
jint m_java_lang_String__regionMatches__ILjava_lang_StringII__Z(jref t, jint to, jref other, jint oo, jint len) {
    return m_java_lang_String__regionMatches__ZILjava_lang_StringII__Z(t, 0, to, other, oo, len);
}
jref m_java_lang_String__stripLeading____Ljava_lang_String(jref t) {
    StringObj *s = S(t);
    jint b = 0;
    while (b < s->length && (s->chars[b] == ' ' || (s->chars[b] >= 9 && s->chars[b] <= 13) || (s->chars[b] >= 0x1C && s->chars[b] <= 0x1F))) b++;
    return b == 0 ? t : j_string_from_chars(s->chars + b, s->length - b);
}
static void sb_room(StringBufferObj *b, jint need) {
    if (need <= b->cap) return;
    jint nc = b->cap * 2 + 2;
    if (nc < need) nc = need;
    jchar *n = (jchar *)malloc((size_t)nc * 2);
    if (b->length) memcpy(n, b->chars, (size_t)b->length * 2);
    b->chars = n;
    b->cap = nc;
}
static jref sb_append_sub(jref t, jref arr, jint off, jint len) {
    if (!arr) { j_throw_npe(); return 0; }
    if (off < 0 || len < 0 || off > ((ArrayObj *)arr)->length - len) { j_throw_class(&CLASS_java_lang_IndexOutOfBoundsException, "append"); return 0; }
    StringBufferObj *b = B(t);
    sb_room(b, b->length + len);
    memcpy(b->chars + b->length, (jchar *)J_ARRDATA(arr) + off, (size_t)len * 2);
    b->length += len;
    return t;
}
static jint sb_last_index_of(jref t, jref s, jint from) {
    StringObj tmp = { { &CLASS_java_lang_String }, B(t)->length, B(t)->chars, 0 };
    return last_index_of(&tmp, S(s), from);
}
static jref sb_replace(jref t, jint start, jint end, jref str) {
    StringBufferObj *b = B(t);
    if (start < 0 || start > b->length || start > end) { j_throw_class(&CLASS_java_lang_StringIndexOutOfBoundsException, "replace"); return 0; }
    if (end > b->length) end = b->length;
    jint n = S(str)->length, nl = b->length - (end - start) + n;
    sb_room(b, nl);
    memmove(b->chars + start + n, b->chars + end, (size_t)(b->length - end) * 2);
    memcpy(b->chars + start, S(str)->chars, (size_t)n * 2);
    b->length = nl;
    return t;
}
#define SB_MORE2(C)                                                                                \
jref m_java_lang_##C##__append__aCII__Ljava_lang_##C(jref t, jref a, jint o, jint n) { return sb_append_sub(t, a, o, n); } \
void m_java_lang_##C##__ensureCapacity__I__V(jref t, jint n) { if (n > 0) sb_room(B(t), n); }        \
jint m_java_lang_##C##__capacity____I(jref t) { return B(t)->cap; }                                  \
void m_java_lang_##C##__trimToSize____V(jref t) { (void)t; }                                         \
jint m_java_lang_##C##__lastIndexOf__Ljava_lang_String__I(jref t, jref s) { return sb_last_index_of(t, s, B(t)->length); } \
jint m_java_lang_##C##__lastIndexOf__Ljava_lang_StringI__I(jref t, jref s, jint f) { return sb_last_index_of(t, s, f); } \
jint m_java_lang_##C##__indexOf__Ljava_lang_StringI__I(jref t, jref s, jint f) {                     \
    StringObj tmp = { { &CLASS_java_lang_String }, B(t)->length, B(t)->chars, 0 };                    \
    return index_of(&tmp, S(s), f); }                                                                 \
jref m_java_lang_##C##__replace__IILjava_lang_String__Ljava_lang_##C(jref t, jint s, jint e, jref str) { return sb_replace(t, s, e, str); }
SB_MORE2(StringBuilder)
SB_MORE2(StringBuffer)

/* ---- Byte, Short, Character statics ------------------------------------------------ */
jint m_java_lang_Byte__toUnsignedInt__B__I(jint b) { return b & 0xff; }
jlong m_java_lang_Byte__toUnsignedLong__B__J(jint b) { return b & 0xff; }
jint m_java_lang_Short__toUnsignedInt__S__I(jint s) { return s & 0xffff; }
jint m_java_lang_Integer__parseInt__Ljava_lang_StringI__I(jref s, jint radix);
jint m_java_lang_Byte__parseByte__Ljava_lang_StringI__B(jref s, jint radix) {
    jint v = m_java_lang_Integer__parseInt__Ljava_lang_StringI__I(s, radix);
    if (J_EXC) return 0;
    if (v < -128 || v > 127) {
        char *c = j_string_to_cstr(s);
        char msg[300];
        snprintf(msg, sizeof msg, "Value out of range. Value:\"%s\" Radix:%d", c, radix);
        free(c);
        j_throw_class(&CLASS_java_lang_NumberFormatException, msg);
        return 0;
    }
    return v;
}

/* String.CASE_INSENSITIVE_ORDER's compare (the object: jlang.c, its class: class_meta.c) */
jint m_java_lang_String__compareToIgnoreCase__Ljava_lang_String__I(jref t, jref s);
jint j_string_cio_compare(jref self, jref a, jref b) {
    (void)self;
    if (!a || !b) { j_throw_npe(); return 0; }
    return m_java_lang_String__compareToIgnoreCase__Ljava_lang_String__I(a, b);
}

/* ---- Character: surrogates and code points ------------------------------------ */
jint m_java_lang_Character__isSurrogate__C__Z(jint c) { return c >= 0xd800 && c <= 0xdfff; }
jint m_java_lang_Character__highSurrogate__I__C(jint cp) { return (jchar)(((uint32_t)cp >> 10) + (0xd800 - (0x10000 >> 10))); }
jint m_java_lang_Character__lowSurrogate__I__C(jint cp) { return (jchar)((cp & 0x3ff) + 0xdc00); }
jint m_java_lang_Character__isSupplementaryCodePoint__I__Z(jint cp) { return cp >= 0x10000 && cp <= 0x10ffff; }
jint m_java_lang_Character__isBmpCodePoint__I__Z(jint cp) { return ((uint32_t)cp >> 16) == 0; }
jint m_java_lang_Character__isValidCodePoint__I__Z(jint cp) { return cp >= 0 && cp <= 0x10ffff; }
jint m_java_lang_Character__charCount__I__I(jint cp) { return cp >= 0x10000 ? 2 : 1; }
jint m_java_lang_Character__isSurrogatePair__CC__Z(jint h, jint l) { return h >= 0xd800 && h <= 0xdbff && l >= 0xdc00 && l <= 0xdfff; }
