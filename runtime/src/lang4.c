/*
 * lang4.c -- more of java.lang's static helpers (Math, Integer, Long,
 * Float, Boolean, Character), as Project Zomboid's server reaches them.
 */
#include "jvm/runtime.h"
#include <math.h>
#include <stdio.h>

extern const jclass CLASS_java_lang_ArithmeticException;
static void overflow(const char *what) { j_throw_class(&CLASS_java_lang_ArithmeticException, what); }

/* ---- Math ----------------------------------------------------------------------- */
jint m_java_lang_Math__addExact__II__I(jint a, jint b) {
    jint r = (jint)((uint32_t)a + (uint32_t)b);
    if (((a ^ r) & (b ^ r)) < 0) overflow("integer overflow");
    return r;
}
jlong m_java_lang_Math__addExact__JJ__J(jlong a, jlong b) {
    jlong r = (jlong)((uint64_t)a + (uint64_t)b);
    if (((a ^ r) & (b ^ r)) < 0) overflow("long overflow");
    return r;
}
jlong m_java_lang_Math__subtractExact__JJ__J(jlong a, jlong b) {
    jlong r = (jlong)((uint64_t)a - (uint64_t)b);
    if (((a ^ b) & (a ^ r)) < 0) overflow("long overflow");
    return r;
}
jint m_java_lang_Math__toIntExact__J__I(jlong v) {
    if (v != (jint)v) overflow("integer overflow");
    return (jint)v;
}
jlong m_java_lang_Math__floorDiv__JI__J(jlong a, jint b) {
    if (b == 0) { overflow("/ by zero"); return 0; }
    if (b == -1) return (jlong)(0ull - (uint64_t)a);
    jlong q = a / b;
    if ((a % b != 0) && ((a < 0) != (b < 0))) q--;
    return q;
}
static void clamp_check(int bad) {
    if (bad) j_throw_class(&CLASS_java_lang_IllegalArgumentException, "min > max");
}
jdouble m_java_lang_Math__clamp__DDD__D(jdouble v, jdouble lo, jdouble hi) {
    clamp_check(lo > hi); return v < lo ? lo : v > hi ? hi : v;
}
jfloat m_java_lang_Math__clamp__FFF__F(jfloat v, jfloat lo, jfloat hi) {
    clamp_check(lo > hi); return v < lo ? lo : v > hi ? hi : v;
}
jlong m_java_lang_Math__clamp__JJJ__J(jlong v, jlong lo, jlong hi) {
    clamp_check(lo > hi); return v < lo ? lo : v > hi ? hi : v;
}
jdouble m_java_lang_Math__copySign__DD__D(jdouble m, jdouble s) { return copysign(m, s); }
jdouble m_java_lang_Math__fma__DDD__D(jdouble a, jdouble b, jdouble c) { return fma(a, b, c); }
jfloat m_java_lang_Math__fma__FFF__F(jfloat a, jfloat b, jfloat c) { return fmaf(a, b, c); }

/* ---- Integer / Long ------------------------------------------------------------------ */
jint m_java_lang_Integer__highestOneBit__I__I(jint v) {
    uint32_t u = (uint32_t)v;
    if (!u) return 0;
    uint32_t b = 1u << 31;
    while (!(u & b)) b >>= 1;
    return (jint)b;
}
jint m_java_lang_Integer__reverse__I__I(jint v) {
    uint32_t u = (uint32_t)v, r = 0;
    for (int i = 0; i < 32; i++) { r = (r << 1) | (u & 1); u >>= 1; }
    return (jint)r;
}
jint m_java_lang_Integer__rotateLeft__II__I(jint v, jint d) {
    uint32_t u = (uint32_t)v; d &= 31;
    return (jint)(d ? (u << d) | (u >> (32 - d)) : u);
}
jlong m_java_lang_Integer__toUnsignedLong__I__J(jint v) { return (jlong)(uint32_t)v; }
jlong m_java_lang_Long__rotateLeft__JI__J(jlong v, jint d) {
    uint64_t u = (uint64_t)v; d &= 63;
    return (jlong)(d ? (u << d) | (u >> (64 - d)) : u);
}
jlong m_java_lang_Long__divideUnsigned__JJ__J(jlong a, jlong b) {
    if (!b) { overflow("/ by zero"); return 0; }
    return (jlong)((uint64_t)a / (uint64_t)b);
}
jlong m_java_lang_Long__max__JJ__J(jlong a, jlong b) { return a > b ? a : b; }
jint m_java_lang_Long__signum__J__I(jlong v) { return v > 0 ? 1 : v < 0 ? -1 : 0; }
jref m_java_lang_Integer__decode__Ljava_lang_String__Ljava_lang_Integer(jref s) {
    if (!s) { j_throw_npe(); return 0; }
    char *c = j_string_to_cstr(s), *p = c, *end;
    int neg = 0;
    if (*p == '-' || *p == '+') neg = *p++ == '-';
    int base = 10;
    if (p[0] == '0' && (p[1] == 'x' || p[1] == 'X')) { base = 16; p += 2; }
    else if (p[0] == '#') { base = 16; p++; }
    else if (p[0] == '0' && p[1]) { base = 8; p++; }
    long long v = *p ? strtoll(p, &end, base) : 0;
    int bad = !*p || *end || v > 2147483648LL || (!neg && v > 2147483647LL);
    free(c);
    if (bad) { j_throw_class(&CLASS_java_lang_NumberFormatException, "For input string"); return 0; }
    return j_box_I((jint)(neg ? -v : v));
}
jref m_java_lang_Integer__getInteger__Ljava_lang_StringI__Ljava_lang_Integer(jref name, jint def) {
    jref m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(jref);
    jref v = name ? m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(name) : 0;
    if (!v) return j_box_I(def);
    jref r = m_java_lang_Integer__decode__Ljava_lang_String__Ljava_lang_Integer(v);
    if (J_EXC) { J_EXC = NULL; return j_box_I(def); }
    return r;
}
jref m_java_lang_Integer__getInteger__Ljava_lang_String__Ljava_lang_Integer(jref name) {
    jref r = m_java_lang_Integer__getInteger__Ljava_lang_StringI__Ljava_lang_Integer(name, 0);
    jref m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(jref);
    return name && m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(name) ? r : 0;
}

/* ---- Float / Boolean / Character ----------------------------------------------------------- */
jint m_java_lang_Float__hashCode__F__I(jfloat v) { return j_hash_F(v); }
jint m_java_lang_Float__isFinite__F__Z(jfloat v) { return isfinite(v) ? 1 : 0; }
jfloat m_java_lang_Float__sum__FF__F(jfloat a, jfloat b) { return a + b; }
jint m_java_lang_Boolean__compare__ZZ__I(jint a, jint b) { return (a != 0) == (b != 0) ? 0 : (a ? 1 : -1); }
jint m_java_lang_Boolean__hashCode__Z__I(jint v) { return v ? 1231 : 1237; }
jref m_java_lang_Boolean__valueOf__Ljava_lang_String__Ljava_lang_Boolean(jref s) {
    jint m_java_lang_Boolean__parseBoolean__Ljava_lang_String__Z(jref);
    return j_box_Z(m_java_lang_Boolean__parseBoolean__Ljava_lang_String__Z(s));
}
jint m_java_lang_Boolean__getBoolean__Ljava_lang_String__Z(jref name) {
    jref m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(jref);
    jint m_java_lang_Boolean__parseBoolean__Ljava_lang_String__Z(jref);
    jref v = name ? m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(name) : 0;
    return v ? m_java_lang_Boolean__parseBoolean__Ljava_lang_String__Z(v) : 0;
}
jint m_java_lang_Character__compare__CC__I(jint a, jint b) { return (jint)(jchar)a - (jint)(jchar)b; }
jint m_java_lang_Character__isHighSurrogate__C__Z(jint c) { return c >= 0xD800 && c <= 0xDBFF; }
jint m_java_lang_Character__isLowSurrogate__C__Z(jint c) { return c >= 0xDC00 && c <= 0xDFFF; }
jint m_java_lang_Character__toCodePoint__CC__I(jint hi, jint lo) {
    return ((hi - 0xD800) << 10) + (lo - 0xDC00) + 0x10000;
}
jint m_java_lang_Character__digit__II__I(jint c, jint radix) {
    int d = c >= '0' && c <= '9' ? c - '0' : c >= 'a' && c <= 'z' ? c - 'a' + 10 :
            c >= 'A' && c <= 'Z' ? c - 'A' + 10 : -1;
    return d >= 0 && d < radix && radix >= 2 && radix <= 36 ? d : -1;
}

/* compareTo on any box: Integer, Long, Float, Boolean, Character, ... (the
 * box tables register it under each descriptor) */
jint j_box_compare(jref a, jref b) {
    if (!b) { j_throw_npe(); return 0; }
    const jclass *c = a->cls;
    BoxObj *x = (BoxObj *)a, *y = (BoxObj *)b;
    if (c == &CLASS_java_lang_Long) return x->v.j < y->v.j ? -1 : x->v.j > y->v.j;
    if (c == &CLASS_java_lang_Float) {
        jint m_java_lang_Float__compare__FF__I(jfloat, jfloat);
        return m_java_lang_Float__compare__FF__I(x->v.f, y->v.f);
    }
    if (c == &CLASS_java_lang_Double) {
        jint m_java_lang_Double__compare__DD__I(jdouble, jdouble);
        return m_java_lang_Double__compare__DD__I(x->v.d, y->v.d);
    }
    if (c == &CLASS_java_lang_Boolean) return m_java_lang_Boolean__compare__ZZ__I(x->v.i, y->v.i);
    return x->v.i < y->v.i ? -1 : x->v.i > y->v.i;
}

/* ---- String constructors the server reaches -------------------------------------------- */
void m_java_lang_String___init___aB__V(jref t, jref a);
void m_java_lang_String___init___aBLjava_lang_String__V(jref t, jref a, jref charset) {
    (void)charset; m_java_lang_String___init___aB__V(t, a);   /* ponytail: always UTF-8 */
}
void m_java_lang_String___init___Ljava_lang_String__V(jref t, jref s) {
    if (!s) { j_throw_npe(); return; }
    ((StringObj *)t)->length = ((StringObj *)s)->length;
    ((StringObj *)t)->chars = ((StringObj *)s)->chars;   /* strings are immutable: share */
    ((StringObj *)t)->hash = ((StringObj *)s)->hash;
}

/* Enum.getDeclaringClass: the enum, also for a constant with its own body
 * (a subclass of the enum) */
jref m_java_lang_Enum__getDeclaringClass____Ljava_lang_Class(jref e) {
    const jclass *c = e->cls;
    if (c->super && c->super != &CLASS_java_lang_Enum) c = c->super;
    return j_class_object(c);
}
jint m_java_lang_Integer__rotateRight__II__I(jint v, jint d) {
    uint32_t u = (uint32_t)v; d &= 31;
    return (jint)(d ? (u >> d) | (u << (32 - d)) : u);
}
jlong m_java_lang_Long__rotateRight__JI__J(jlong v, jint d) {
    uint64_t u = (uint64_t)v; d &= 63;
    return (jlong)(d ? (u >> d) | (u << (64 - d)) : u);
}
jint m_java_lang_Integer__compareUnsigned__II__I(jint a, jint b) {
    return (uint32_t)a < (uint32_t)b ? -1 : (uint32_t)a > (uint32_t)b;
}
jint m_java_lang_Long__compareUnsigned__JJ__I(jlong a, jlong b) {
    return (uint64_t)a < (uint64_t)b ? -1 : (uint64_t)a > (uint64_t)b;
}
jint m_java_lang_Character__forDigit__II__C(jint d, jint radix) {
    if (radix < 2 || radix > 36 || d < 0 || d >= radix) return 0;
    return d < 10 ? '0' + d : 'a' + d - 10;
}

/* String.join(delimiter, Iterable); the array form is in strings2.c */
static void join_add(jref sb, jref s) { j_cat_str(sb, s ? j_to_string(s) : j_strlit("null")); }
jref m_java_lang_String__join__Ljava_lang_CharSequenceLjava_lang_Iterable__Ljava_lang_String(jref delim, jref it) {
    if (!delim || !it) { j_throw_npe(); return 0; }
    typedef jref (*itfn)(jref);
    typedef jint (*hasfn)(jref);
    jref iter = ((itfn)j_vfind(it->cls, "iterator", "()Ljava/util/Iterator;"))(it);
    if (J_EXC) return 0;
    hasfn has = (hasfn)j_vfind(iter->cls, "hasNext", "()Z");
    itfn next = (itfn)j_vfind(iter->cls, "next", "()Ljava/lang/Object;");
    jref sb = j_cat_begin();
    jref d = j_to_string(delim);
    int first = 1;
    while (has(iter)) {
        if (J_EXC) return 0;
        jref e = next(iter);
        if (J_EXC) return 0;
        if (!first) j_cat_str(sb, d);
        join_add(sb, e);
        first = 0;
    }
    return J_EXC ? 0 : j_cat_end(sb);
}
