/*
 * jlang2.c -- more java.lang: Double/Float/Integer/Long statics, the rest of
 * Math, and System's properties and line separator.
 */
#include "jvm/runtime.h"
#include <stdio.h>
#include <math.h>
#include <errno.h>
#include <ctype.h>

/* ---- Double / Float ------------------------------------------------------ */
jint m_java_lang_Double__isNaN__D__Z(jdouble v) { return v != v; }
jint m_java_lang_Double__isInfinite__D__Z(jdouble v) { return isinf(v) ? 1 : 0; }
jint m_java_lang_Double__isFinite__D__Z(jdouble v) { return isfinite(v) ? 1 : 0; }
jint m_java_lang_Float__isNaN__F__Z(jfloat v) { return v != v; }
jint m_java_lang_Float__isInfinite__F__Z(jfloat v) { return isinf(v) ? 1 : 0; }
jint m_java_lang_Double__isNaN____Z(jref t) { jdouble v = ((BoxObj *)t)->v.d; return v != v; }
jint m_java_lang_Double__isInfinite____Z(jref t) { return isinf(((BoxObj *)t)->v.d) ? 1 : 0; }
jlong m_java_lang_Double__doubleToRawLongBits__D__J(jdouble v) { jlong b; memcpy(&b, &v, 8); return b; }
jdouble m_java_lang_Double__longBitsToDouble__J__D(jlong b) { jdouble v; memcpy(&v, &b, 8); return v; }
jint m_java_lang_Float__floatToRawIntBits__F__I(jfloat v) { jint b; memcpy(&b, &v, 4); return b; }
jfloat m_java_lang_Float__intBitsToFloat__I__F(jint b) { jfloat v; memcpy(&v, &b, 4); return v; }
jint m_java_lang_Double__hashCode__D__I(jdouble v) { return j_hash_D(v); }
jref m_java_lang_Double__toString__D__Ljava_lang_String(jdouble v) {
    char b[48]; j_format_double(b, sizeof b, v); return j_string_from_utf8(b, -1);
}
jref m_java_lang_Float__toString__F__Ljava_lang_String(jfloat v) {
    char b[48]; j_format_float(b, sizeof b, v); return j_string_from_utf8(b, -1);
}

/* Double.parseDouble: Java's grammar (decimal, hex 0x..p.., Infinity, NaN,
 * an optional d/f suffix, surrounding whitespace) */
static int parse_double(jref s, jdouble *out) {
    if (!s) { j_throw_npe(); return 0; }
    char *c = j_string_to_cstr(s);
    char *p = c, *e;
    while (*p && (unsigned char)*p <= ' ') p++;
    size_t n = strlen(p);
    while (n && (unsigned char)p[n - 1] <= ' ') p[--n] = 0;
    if (n && strchr("dDfF", p[n - 1]) && !(n >= 2 && (p[n - 2] == 'x' || p[n - 2] == 'X'))) p[--n] = 0;
    int ok = 0;
    const char *q = p + (*p == '+' || *p == '-');
    if (!strcmp(q, "Infinity")) { *out = *p == '-' ? -INFINITY : INFINITY; ok = 1; }
    else if (!strcmp(q, "NaN")) { *out = NAN; ok = 1; }
    else if (n && (isdigit((unsigned char)*q) || *q == '.') && !strpbrk(q, "iInN")
             && (!strpbrk(q, "xX") || strpbrk(q, "pP"))) {      /* Java's hex needs a p exponent */
        errno = 0;
        *out = strtod(p, &e);
        ok = *e == 0;
    }
    free(c);
    if (!ok) {
        char *m = j_string_to_cstr(s);
        char msg[200];
        snprintf(msg, sizeof msg, n ? "For input string: \"%s\"" : "empty String", m);
        free(m);
        j_throw_class(&CLASS_java_lang_NumberFormatException, msg);
    }
    return ok;
}
jdouble m_java_lang_Double__parseDouble__Ljava_lang_String__D(jref s) { jdouble v = 0; parse_double(s, &v); return v; }
jfloat m_java_lang_Float__parseFloat__Ljava_lang_String__F(jref s) { jdouble v = 0; parse_double(s, &v); return (jfloat)v; }
jref m_java_lang_Double__valueOf__Ljava_lang_String__Ljava_lang_Double(jref s) {
    jdouble v = 0;
    return parse_double(s, &v) ? j_box_D(v) : 0;
}
jint m_java_lang_Double__compareTo__Ljava_lang_Double__I(jref a, jref b) {
    jint m_java_lang_Double__compare__DD__I(jdouble, jdouble);
    return m_java_lang_Double__compare__DD__I(((BoxObj *)a)->v.d, ((BoxObj *)b)->v.d);
}

/* ---- Integer / Long --------------------------------------------------------- */
jint m_java_lang_Integer__numberOfLeadingZeros__I__I(jint v) {
    uint32_t u = (uint32_t)v; jint n = 0;
    if (!u) return 32;
    while (!(u & 0x80000000u)) { u <<= 1; n++; }
    return n;
}
jint m_java_lang_Integer__numberOfTrailingZeros__I__I(jint v) {
    uint32_t u = (uint32_t)v; jint n = 0;
    if (!u) return 32;
    while (!(u & 1)) { u >>= 1; n++; }
    return n;
}
jint m_java_lang_Integer__bitCount__I__I(jint v) { uint32_t u = (uint32_t)v; jint n = 0; while (u) { n += u & 1; u >>= 1; } return n; }
jint m_java_lang_Integer__signum__I__I(jint v) { return v > 0 ? 1 : (v < 0 ? -1 : 0); }
jint m_java_lang_Integer__max__II__I(jint a, jint b) { return a > b ? a : b; }
jint m_java_lang_Integer__min__II__I(jint a, jint b) { return a < b ? a : b; }
jint m_java_lang_Integer__parseInt__Ljava_lang_StringI__I(jref s, jint radix) {
    char *c = j_string_to_cstr(s), *e;
    errno = 0;
    long long v = strtoll(c, &e, radix);
    int bad = !*c || *e || errno || v < INT32_MIN || v > INT32_MAX || (*c == ' ');
    free(c);
    if (bad) { j_throw_class(&CLASS_java_lang_NumberFormatException, "For input string"); return 0; }
    return (jint)v;
}
jref m_java_lang_Integer__toString____Ljava_lang_String(jref t) {
    char b[16]; snprintf(b, sizeof b, "%d", ((BoxObj *)t)->v.i); return j_string_from_utf8(b, -1);
}
jref m_java_lang_Integer__toBinaryString__I__Ljava_lang_String(jint v) {
    char b[40]; int n = 0; uint32_t u = (uint32_t)v;
    do { b[n++] = (char)('0' + (u & 1)); u >>= 1; } while (u);
    for (int i = 0; i < n / 2; i++) { char t = b[i]; b[i] = b[n - 1 - i]; b[n - 1 - i] = t; }
    b[n] = 0;
    return j_string_from_utf8(b, -1);
}
jint m_java_lang_Long__numberOfLeadingZeros__J__I(jlong v) {
    uint64_t u = (uint64_t)v; jint n = 0;
    if (!u) return 64;
    while (!(u & 0x8000000000000000ull)) { u <<= 1; n++; }
    return n;
}
jref m_java_lang_Long__toHexString__J__Ljava_lang_String(jlong v) {
    char b[24]; snprintf(b, sizeof b, "%llx", (unsigned long long)v); return j_string_from_utf8(b, -1);
}
jint m_java_lang_Long__compare__JJ__I(jlong a, jlong b) { return a < b ? -1 : (a > b ? 1 : 0); }

/* ---- Math ---------------------------------------------------------------------- */
jdouble m_java_lang_Math__acos__D__D(jdouble a) { return acos(a); }
jdouble m_java_lang_Math__asin__D__D(jdouble a) { return asin(a); }
jdouble m_java_lang_Math__atan__D__D(jdouble a) { return atan(a); }
jdouble m_java_lang_Math__cosh__D__D(jdouble a) { return cosh(a); }
jdouble m_java_lang_Math__sinh__D__D(jdouble a) { return sinh(a); }
jdouble m_java_lang_Math__tanh__D__D(jdouble a) { return tanh(a); }
jdouble m_java_lang_Math__exp__D__D(jdouble a) { return exp(a); }
jdouble m_java_lang_Math__log__D__D(jdouble a) { return log(a); }
jdouble m_java_lang_Math__log10__D__D(jdouble a) { return log10(a); }
jdouble m_java_lang_Math__cbrt__D__D(jdouble a) { return cbrt(a); }
jdouble m_java_lang_Math__hypot__DD__D(jdouble a, jdouble b) { return hypot(a, b); }
jdouble m_java_lang_Math__rint__D__D(jdouble a) { return nearbyint(a); }
jdouble m_java_lang_Math__signum__D__D(jdouble a) { return a > 0 ? 1.0 : a < 0 ? -1.0 : a; }
jdouble m_java_lang_Math__toDegrees__D__D(jdouble a) { return a * (180.0 / 3.141592653589793); }
jdouble m_java_lang_Math__toRadians__D__D(jdouble a) { return a / 180.0 * 3.141592653589793; }
jdouble m_java_lang_Math__random____D(void) { return (double)rand() / ((double)RAND_MAX + 1.0); }
jfloat m_java_lang_Math__signum__F__F(jfloat a) { return a > 0 ? 1.0f : a < 0 ? -1.0f : a; }
jint m_java_lang_Math__floorDiv__II__I(jint a, jint b) { jint q = j_idiv(a, b); if ((a % b != 0) && ((a ^ b) < 0)) q--; return q; }
jint m_java_lang_Math__floorMod__II__I(jint a, jint b) { jint m = j_irem(a, b); if (m != 0 && ((m ^ b) < 0)) m += b; return m; }
jint m_java_lang_Math__clamp__JII__I(jlong v, jint lo, jint hi) { return (jint)(v < lo ? lo : v > hi ? hi : v); }
jdouble m_java_lang_StrictMath__floor__D__D(jdouble a) { return floor(a); }

/* ---- System ---------------------------------------------------------------------- */
jref m_java_lang_System__lineSeparator____Ljava_lang_String(void) { return j_strlit("\n"); }
jref m_java_lang_System__getProperty__Ljava_lang_StringLjava_lang_String__Ljava_lang_String(jref k, jref def) {
    jref m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(jref);
    jref v = m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(k);
    return v ? v : def;
}
jref m_java_lang_System__getenv__Ljava_lang_String__Ljava_lang_String(jref k) { (void)k; return 0; }

/* ---- Objects extras -------------------------------------------------------------- */
jref m_java_util_Objects__requireNonNullElse__Ljava_lang_ObjectLjava_lang_Object__Ljava_lang_Object(jref a, jref b) {
    if (a) return a;
    if (!b) j_throw_npe();
    return b;
}
jint m_java_util_Objects__hash__aLjava_lang_Object__I(jref arr) {
    if (!arr) return 0;
    ArrayObj *a = (ArrayObj *)arr;
    uint32_t h = 1;
    for (jint i = 0; i < a->length; i++) h = 31u * h + (uint32_t)j_hashcode(((jref *)J_ARRDATA(a))[i]);
    return (jint)h;
}
jint m_java_util_Objects__equals__Ljava_lang_ObjectLjava_lang_Object__Z(jref a, jref b);
jlong m_java_lang_Math__floorDiv__JJ__J(jlong a, jlong b) { jlong q = j_ldiv(a, b); if ((a % b != 0) && ((a ^ b) < 0)) q--; return q; }
jlong m_java_lang_Math__floorMod__JJ__J(jlong a, jlong b) { jlong m = j_lrem(a, b); if (m != 0 && ((m ^ b) < 0)) m += b; return m; }
jint m_java_lang_Math__floorMod__JI__I(jlong a, jint b) { return (jint)m_java_lang_Math__floorMod__JJ__J(a, b); }
