/*
 * jlang3.c -- java.util.Random (the exact algorithm, so seeded sequences
 * match), Throwable/Thread/Class introspection the runtime can answer
 * without frames or full reflection, the classlib's file natives, and more
 * parsing and conversion statics.
 */
#if !defined(_WIN32) && !defined(_POSIX_C_SOURCE)
#define _POSIX_C_SOURCE 200809L
#endif
#include "jvm/runtime.h"
#include <stdio.h>
#include <errno.h>
#include <sys/stat.h>
#ifndef S_ISDIR
#define S_ISDIR(m) (((m) & _S_IFMT) == _S_IFDIR)
#endif
#ifdef _WIN32
#include <direct.h>
#define getcwd _getcwd
#else
#include <unistd.h>
#endif

/* ---- java.util.Random --------------------------------------------------- */
#define RMASK ((1ull << 48) - 1)
static jint rnext(jref t, int bits) {
    RandomObj *r = (RandomObj *)t;
    r->seed = (r->seed * 0x5DEECE66Dull + 0xBull) & RMASK;
    return (jint)(int64_t)(r->seed >> (48 - bits));
}
void m_java_util_Random___init___J__V(jref t, jlong seed) { ((RandomObj *)t)->seed = ((uint64_t)seed ^ 0x5DEECE66Dull) & RMASK; }
void m_java_util_Random__setSeed__J__V(jref t, jlong seed) { ((RandomObj *)t)->seed = ((uint64_t)seed ^ 0x5DEECE66Dull) & RMASK; }
jint m_java_util_Random__nextInt__I__I(jref t, jint bound) {
    if (bound <= 0) { j_throw_class(&CLASS_java_lang_IllegalArgumentException, "bound must be positive"); return 0; }
    if ((bound & -bound) == bound) return (jint)(((int64_t)bound * (int64_t)rnext(t, 31)) >> 31);
    jint bits, val;
    do { bits = rnext(t, 31); val = bits % bound; } while (bits - val + (bound - 1) < 0);
    return val;
}
jlong m_java_util_Random__nextLong____J(jref t) { return (jlong)(((uint64_t)(int64_t)rnext(t, 32) << 32) + (uint64_t)(int64_t)rnext(t, 32)); }
jdouble m_java_util_Random__nextDouble____D(jref t) {
    int64_t hi = rnext(t, 26), lo = rnext(t, 27);
    return (jdouble)((hi << 27) + lo) * (1.0 / 9007199254740992.0);
}
jfloat m_java_util_Random__nextFloat____F(jref t) { return (jfloat)rnext(t, 24) / (jfloat)(1 << 24); }
jint m_java_util_Random__nextBoolean____Z(jref t) { return rnext(t, 1) != 0; }

/* ---- Throwable / Thread: no recorded frames ------------------------------ */
/* empty StackTraceElement[]s: element class left unset so the runtime links without the classlib */
jref m_java_lang_Throwable__getStackTrace____aLjava_lang_StackTraceElement(jref t) {
    (void)t; return j_anewarray(0, 0);
}
jref m_java_lang_Throwable__getSuppressed____aLjava_lang_Throwable(jref t) {
    (void)t; return j_anewarray(&CLASS_java_lang_Throwable, 0);
}
void m_java_lang_Throwable__setStackTrace__aLjava_lang_StackTraceElement__V(jref t, jref a) { (void)t; (void)a; }
/* printStackTrace(PrintStream / PrintWriter): the toString line, through the
 * stream's println */
static void print_to(jref t, jref stream) {
    jref s = j_to_string(t);
    if (J_EXC || !stream) return;
    typedef void (*pfn)(jref, jref);
    pfn p = (pfn)j_vfind_opt(stream->cls, "println", "(Ljava/lang/String;)V");
    if (!p) p = (pfn)j_vfind_opt(stream->cls, "println", "(Ljava/lang/Object;)V");
    if (p) p(stream, s);
}
void m_java_lang_Throwable__printStackTrace__Ljava_io_PrintStream__V(jref t, jref ps) { print_to(t, ps); }
void m_java_lang_Throwable__printStackTrace__Ljava_io_PrintWriter__V(jref t, jref pw) { print_to(t, pw); }

jref m_java_lang_Thread__getName____Ljava_lang_String(jref t) { (void)t; return j_strlit("main"); }
jref m_java_lang_Thread__getStackTrace____aLjava_lang_StackTraceElement(jref t) {
    (void)t; return j_anewarray(0, 0);
}
jint m_java_lang_Thread__isInterrupted____Z(jref t) { (void)t; return 0; }
void m_java_lang_Thread__interrupt____V(jref t) { (void)t; }
jint m_java_lang_Thread__isDaemon____Z(jref t) { (void)t; return 0; }
void m_java_lang_Thread__setDaemon__Z__V(jref t, jint d) { (void)t; (void)d; }
void m_java_lang_Thread__setName__Ljava_lang_String__V(jref t, jref n) { (void)t; (void)n; }
jint m_java_lang_Thread__isAlive____Z(jref t) { (void)t; return 0; }
jlong m_java_lang_Thread__getId____J(jref t) { (void)t; return 1; }
jlong m_java_lang_Thread__threadId____J(jref t) { (void)t; return 1; }

/* ---- Class ------------------------------------------------------------------ */
jref m_java_lang_Class__getSuperclass____Ljava_lang_Class(jref t) {
    const jclass *c = ((ClassObj *)t)->target;
    return c && c->super ? j_class_object(c->super) : 0;
}
jref m_java_lang_Class__getInterfaces____aLjava_lang_Class(jref t) {
    const jclass *c = ((ClassObj *)t)->target;
    jint n = c ? (jint)c->num_interfaces : 0;
    jref a = j_anewarray(&CLASS_java_lang_Class, n);
    for (jint i = 0; i < n; i++) *j_aref(a, i) = j_class_object(c->interfaces[i]);
    return a;
}
jref m_java_lang_Class__getComponentType____Ljava_lang_Class(jref t) {
    const jclass *c = ((ClassObj *)t)->target;
    return c && c->element ? j_class_object(c->element) : 0;   /* ponytail: element classes aren't recorded yet */
}
jint m_java_lang_Class__isArray____Z(jref t) {
    const jclass *c = ((ClassObj *)t)->target;
    return c && c->name && c->name[0] == '[';
}
jint m_java_lang_Class__isInterface____Z(jref t) {
    const jclass *c = ((ClassObj *)t)->target;
    return c && !c->super && c != &CLASS_java_lang_Object && c->name && c->name[0] != '[';
}
jint m_java_lang_Class__isAssignableFrom__Ljava_lang_Class__Z(jref t, jref o) {
    return j_is_subclass(((ClassObj *)o)->target, ((ClassObj *)t)->target);
}
jint m_java_lang_Class__hashCode____I(jref t) { return (jint)(uint32_t)((uintptr_t)((ClassObj *)t)->target >> 3); }

/* ---- strings, parsing ---------------------------------------------------------- */
jref m_java_lang_String__toLowerCase____Ljava_lang_String(jref);
jref m_java_lang_String__toUpperCase____Ljava_lang_String(jref);
jref m_java_lang_String__toLowerCase__Ljava_util_Locale__Ljava_lang_String(jref t, jref l) { (void)l; return m_java_lang_String__toLowerCase____Ljava_lang_String(t); }
jref m_java_lang_String__toUpperCase__Ljava_util_Locale__Ljava_lang_String(jref t, jref l) { (void)l; return m_java_lang_String__toUpperCase____Ljava_lang_String(t); }

jref m_java_lang_Integer__toString__II__Ljava_lang_String(jint v, jint radix) {
    if (radix < 2 || radix > 36) radix = 10;
    char b[40]; int n = 0, neg = v < 0;
    int64_t x = neg ? -(int64_t)v : v;
    do { int d = (int)(x % radix); b[n++] = (char)(d < 10 ? '0' + d : 'a' + d - 10); x /= radix; } while (x);
    if (neg) b[n++] = '-';
    for (int i = 0; i < n / 2; i++) { char c = b[i]; b[i] = b[n - 1 - i]; b[n - 1 - i] = c; }
    b[n] = 0;
    return j_string_from_utf8(b, -1);
}
jlong m_java_lang_Long__parseLong__Ljava_lang_StringI__J(jref s, jint radix) {
    char *c = j_string_to_cstr(s), *e;
    errno = 0;
    long long v = strtoll(c, &e, radix);
    int bad = !*c || *e || errno || *c == ' ';
    free(c);
    if (bad) { j_throw_class(&CLASS_java_lang_NumberFormatException, "For input string"); return 0; }
    return (jlong)v;
}
jint m_java_lang_Integer__parseInt__Ljava_lang_String__I(jref);
jlong m_java_lang_Long__parseLong__Ljava_lang_String__J(jref);
jfloat m_java_lang_Float__parseFloat__Ljava_lang_String__F(jref);
jref m_java_lang_Long__valueOf__Ljava_lang_String__Ljava_lang_Long(jref s) { jlong v = m_java_lang_Long__parseLong__Ljava_lang_String__J(s); return J_EXC ? 0 : j_box_J(v); }
jref m_java_lang_Float__valueOf__Ljava_lang_String__Ljava_lang_Float(jref s) { jfloat v = m_java_lang_Float__parseFloat__Ljava_lang_String__F(s); return J_EXC ? 0 : j_box_F(v); }
static jint ranged(jref s, jint lo, jint hi) {
    jint v = m_java_lang_Integer__parseInt__Ljava_lang_String__I(s);
    if (!J_EXC && (v < lo || v > hi)) j_throw_class(&CLASS_java_lang_NumberFormatException, "Value out of range");
    return v;
}
jref m_java_lang_Short__valueOf__Ljava_lang_String__Ljava_lang_Short(jref s) { jint v = ranged(s, -32768, 32767); return J_EXC ? 0 : j_box_S(v); }
jref m_java_lang_Byte__valueOf__Ljava_lang_String__Ljava_lang_Byte(jref s) { jint v = ranged(s, -128, 127); return J_EXC ? 0 : j_box_B(v); }
jint m_java_lang_Short__parseShort__Ljava_lang_String__S(jref s) { return ranged(s, -32768, 32767); }
jint m_java_lang_Byte__parseByte__Ljava_lang_String__B(jref s) { return ranged(s, -128, 127); }

void m_java_util_Vector__setElementAt__Ljava_lang_ObjectI__V(jref t, jref e, jint i) {
    VectorObj *v = (VectorObj *)t;
    if ((uint32_t)i >= (uint32_t)v->size) { J_AIOOBE(i); return; }
    v->elems[i] = e;
}

/* ---- the classlib's java.io natives (classlib/src/java/io) ----------------------- */
jref m_java_io_File__cwd0____Ljava_lang_String(void) {
    char b[4096];
    if (!getcwd(b, sizeof b)) b[0] = 0;
    for (char *p = b; *p; p++) if (*p == '\\') *p = '/';
    return j_string_from_utf8(b, -1);
}
jint m_java_io_File__stat0__Ljava_lang_String__I(jref path) {
    char *p = j_string_to_cstr(path);
    struct stat st;
    int r = stat(p, &st);
    free(p);
    if (r != 0) return -1;
    return S_ISDIR(st.st_mode) ? 1 : 0;
}
jlong m_java_io_File__size0__Ljava_lang_String__J(jref path) {
    char *p = j_string_to_cstr(path);
    struct stat st;
    int r = stat(p, &st);
    free(p);
    return r == 0 ? (jlong)st.st_size : 0;
}
jlong m_java_io_FileInputStream__open0__Ljava_lang_String__J(jref name) {
    char *p = j_string_to_cstr(name);
    FILE *f = fopen(p, "rb");
    free(p);
    return (jlong)(intptr_t)f;
}
jint m_java_io_FileInputStream__read0__J__I(jlong h) {
    int c = h ? fgetc((FILE *)(intptr_t)h) : EOF;
    return c == EOF ? -1 : c;
}
jint m_java_io_FileInputStream__readBytes0__JaBII__I(jlong h, jref b, jint off, jint len) {
    if (!h) return -1;
    size_t n = fread((char *)J_ARRDATA(b) + off, 1, (size_t)len, (FILE *)(intptr_t)h);
    return n == 0 ? -1 : (jint)n;
}
void m_java_io_FileInputStream__close0__J__V(jlong h) { if (h) fclose((FILE *)(intptr_t)h); }

/* ---- java.lang.reflect.Array ------------------------------------------------ */
jref m_java_lang_reflect_Array__newInstance__Ljava_lang_ClassI__Ljava_lang_Object(jref cls, jint n) {
    if (!cls) { j_throw_npe(); return 0; }
    const jclass *c = ((ClassObj *)cls)->target;
    const char *nm = c && c->name ? c->name : "";
    static const struct { const char *n; uint8_t at; } prims[] = {
        { "boolean", J_AT_Z }, { "byte", J_AT_B }, { "char", J_AT_C }, { "short", J_AT_S },
        { "int", J_AT_I }, { "long", J_AT_J }, { "float", J_AT_F }, { "double", J_AT_D } };
    for (unsigned i = 0; i < sizeof prims / sizeof prims[0]; i++)
        if (!strcmp(nm, prims[i].n)) return j_newarray(prims[i].at, n);
    return j_anewarray(c, n);
}
jint m_java_lang_reflect_Array__getLength__Ljava_lang_Object__I(jref a) { return j_arraylength(a); }
