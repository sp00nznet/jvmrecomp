/*
 * jni.c -- the Java Native Interface for native libraries linked into a
 * jvmrecomp program: a JNIEnv function table (the JNI specification's slot
 * order, tools/gen_jni.py), a JavaVM, and the binding of a lifted class's
 * native methods to their Java_* functions.
 *
 * Binding: the lift's weak stub for a native method (_weak.c) asks
 * j_jni_bind() for its implementation: one registered with RegisterNatives,
 * else the Java_<class>_<method> (then the __<signature> overload name)
 * exported by the program itself (dlsym / GetProcAddress on the executable;
 * JNIEXPORT exports them). System.loadLibrary("x") runs the library's
 * JNI_OnLoad_x if the program has one (JNI's statically linked libraries).
 *
 * References: objects never move, so a jobject is the object's address.
 * Local references need no table (the collector scans native stacks); a
 * global reference is kept alive in a Java array the collector sees.
 * jclass is the java.lang.Class object; jmethodID points at the method's
 * reflection metadata (with its class), jfieldID at the field's.
 * Calls (Call<Type>Method...) box their arguments into an Object[] and go
 * through the reflection invokers (reflect2.c's shapes).
 *
 * ponytail: no local-frame bookkeeping, weak global references are strong,
 * DefineClass/ToReflected*, GetModule and virtual threads aren't there (an
 * unfilled slot aborts with its name).
 */
#if !defined(_WIN32) && !defined(_GNU_SOURCE)
#define _GNU_SOURCE
#endif
#include "jvm/runtime.h"
#include "jni_slots.h"
#include <stdarg.h>
#include <stdio.h>
#ifdef _WIN32
/* not <windows.h>: its GetVersion and friends would clash with the JNI names */
__declspec(dllimport) void *__stdcall GetModuleHandleA(const char *name);
__declspec(dllimport) void *__stdcall GetProcAddress(void *module, const char *name);
#else
#include <dlfcn.h>
#endif

typedef uint8_t jboolean_;
extern const jclass CLASS_java_lang_NoClassDefFoundError, CLASS_java_lang_NoSuchMethodError,
    CLASS_java_lang_NoSuchFieldError, CLASS_java_lang_UnsupportedOperationException;
typedef union { jboolean_ z; jbyte b; jchar c; jshort s; jint i; jlong j; jfloat f; jdouble d; jref l; } jvalue_;
typedef struct { char *name; char *signature; void *fnPtr; } native_method_;

static void *g_env_table[JS_COUNT];
static void *const *g_env = g_env_table;         /* a JNIEnv is a pointer to the table pointer */
static void *g_vm_table[8];
static void *const *g_vm = g_vm_table;

void *j_jni_env(void);

/* ---- classes, methods, fields ------------------------------------------------------- */
static int next_param(const char **d);
static const jclass *cls_of(jref c) { return c ? ((ClassObj *)c)->target : NULL; }
typedef struct jmid { const jclass *owner; const jrefl_method *m; } jmid;

static jref FindClass(void *env, const char *name) {
    (void)env;
    const jclass *j_class_for_name(const char *name);
    const jclass *k = name && name[0] == '[' ? NULL : j_class_for_name(name);
    const jrefl_class *r = k ? j_refl_of(k) : NULL;
    if (k && !r) return j_class_object(k);           /* a runtime class */
    if (!r) {
        char m[300];
        snprintf(m, sizeof m, "%s", name);
        for (char *p = m; *p; p++) if (*p == '/') *p = '.';
        j_throw_class(&CLASS_java_lang_NoClassDefFoundError, m);
        return 0;
    }
    if (r->clinit) { r->clinit(); if (J_EXC) return 0; }
    return j_class_object(r->cls);
}
static jref GetSuperclass(void *env, jref c) {
    (void)env; const jclass *k = cls_of(c);
    return k && k->super ? j_class_object(k->super) : 0;
}
static uint8_t IsAssignableFrom(void *env, jref a, jref b) { (void)env; return j_is_subclass(cls_of(a), cls_of(b)) ? 1 : 0; }
static jref GetObjectClass(void *env, jref o) { (void)env; return o ? j_class_object(o->cls) : 0; }
static uint8_t IsInstanceOf(void *env, jref o, jref c) { (void)env; return !o || j_instanceof(o, cls_of(c)); }
static uint8_t IsSameObject(void *env, jref a, jref b) { (void)env; return a == b; }
static jint GetVersion(void *env) { (void)env; return 0x00150000; }

/* methods: the class or its lifted superclasses (statics: the class only) */
static jmid *find_method(jref c, const char *name, const char *sig, int is_static) {
    const jclass *k = cls_of(c);
    for (const jclass *x = k; x; x = is_static ? NULL : x->super) {
        const jrefl_class *r = j_refl_of(x);
        for (uint32_t i = 0; r && i < r->nmethods; i++) {
            const jrefl_method *m = &r->methods[i];
            if (strcmp(m->name, name) || strcmp(m->desc, sig) || !(m->access & 0x0008) != !is_static) continue;
            jmid *id = (jmid *)malloc(sizeof *id);   /* ponytail: one per lookup, never freed */
            id->owner = x; id->m = m;
            if (r->clinit) r->clinit();
            return id;
        }
    }
    /* a runtime class: its dispatch table (instance methods only) */
    if (!is_static && k && !j_refl_of(k)) {
        void *fn = j_vfind_opt(k, name, sig);
        if (fn) {
            jrefl_method *m = (jrefl_method *)calloc(1, sizeof *m);
            m->name = name; m->desc = sig; m->fn = fn; m->invoke = NULL;   /* NULL: generic call */
            m->name = strcpy((char *)malloc(strlen(name) + 1), name);
            m->desc = strcpy((char *)malloc(strlen(sig) + 1), sig);
            jmid *id = (jmid *)malloc(sizeof *id);
            id->owner = k; id->m = m;
            return id;
        }
    }
    char msg[400];
    snprintf(msg, sizeof msg, "%s.%s%s", k ? k->name : "?", name, sig);
    j_throw_class(&CLASS_java_lang_NoSuchMethodError, msg);
    return NULL;
}

/* a runtime method (no generated invoker): integer and reference arguments
 * and results only, called through one all-integer signature (both x86-64
 * calling conventions pass these in the same registers whatever the
 * callee declares). ponytail: float/double runtime methods aren't callable
 * from JNI. */
static jref generic_invoke(const jrefl_method *m, void *fn, jref recv, jref args) {
    uint64_t a[6] = { (uint64_t)(uintptr_t)recv };
    const char *d = m->desc + 1;
    int n = 1, t;
    while ((t = next_param(&d)) != 0) {
        if (n >= 6 || t == 'F' || t == 'D') {
            j_throw_class(&CLASS_java_lang_UnsupportedOperationException, "JNI call of a runtime method of this shape");
            return 0;
        }
        jref v = *j_aref(args, n - 1);
        a[n++] = t == 'L' ? (uint64_t)(uintptr_t)v : t == 'J' ? (uint64_t)j_unbox_J(v) : (uint64_t)(int64_t)j_unbox_I(v);
    }
    char rt = *(strchr(m->desc, ')') + 1);
    if (rt == 'F' || rt == 'D') {
        j_throw_class(&CLASS_java_lang_UnsupportedOperationException, "JNI call of a runtime method of this shape");
        return 0;
    }
    uint64_t r = ((uint64_t (*)(uint64_t, uint64_t, uint64_t, uint64_t, uint64_t, uint64_t))fn)(a[0], a[1], a[2], a[3], a[4], a[5]);
    if (J_EXC) return 0;
    switch (rt) {
        case 'V': return 0;
        case 'L': case '[': return (jref)(uintptr_t)r;
        case 'J': return j_box_J((jlong)r);
        case 'Z': return j_box_Z((jint)(r & 0xff));
        case 'B': return j_box_B((jbyte)r);
        case 'C': return j_box_C((jchar)r);
        case 'S': return j_box_S((jshort)r);
        default: return j_box_I((jint)r);
    }
}
static void *GetMethodID(void *env, jref c, const char *n, const char *s) { (void)env; return find_method(c, n, s, 0); }
static void *GetStaticMethodID(void *env, jref c, const char *n, const char *s) { (void)env; return find_method(c, n, s, 1); }

static const jfield_info *find_field(jref c, const char *name, const char *sig, int is_static) {
    for (const jclass *x = cls_of(c); x; x = x->super)
        for (const jfield_info *f = j_fields; f->cls; f++)
            if (f->cls == x && !strcmp(f->name, name) && !strcmp(f->desc, sig) && (f->addr != NULL) == is_static) {
                if (is_static) { const jrefl_class *r = j_refl_of(x); if (r && r->clinit) r->clinit(); }
                return f;
            }
    j_throw_class(&CLASS_java_lang_NoSuchFieldError, name);
    return NULL;
}
static const void *GetFieldID(void *env, jref c, const char *n, const char *s) { (void)env; return find_field(c, n, s, 0); }
static const void *GetStaticFieldID(void *env, jref c, const char *n, const char *s) { (void)env; return find_field(c, n, s, 1); }

/* ---- calls: box the arguments, call through the method's invoker -------------------- */
static int next_param(const char **d) {    /* the type letter of the next parameter; 0 at ')' */
    const char *p = *d;
    if (*p == ')') return 0;
    char t = *p;
    if (t == '[') { while (*p == '[') p++; if (*p == 'L') p = strchr(p, ';'); p++; *d = p; return 'L'; }
    if (t == 'L') { *d = strchr(p, ';') + 1; return 'L'; }
    *d = p + 1;
    return t;
}
static jref box_arg(int t, va_list *ap, const jvalue_ *av, int i) {
    if (av) {
        switch (t) {
            case 'Z': return j_box_Z(av[i].z); case 'B': return j_box_B(av[i].b); case 'C': return j_box_C(av[i].c);
            case 'S': return j_box_S(av[i].s); case 'I': return j_box_I(av[i].i); case 'J': return j_box_J(av[i].j);
            case 'F': return j_box_F(av[i].f); case 'D': return j_box_D(av[i].d); default: return av[i].l;
        }
    }
    switch (t) {   /* C's default argument promotions */
        case 'Z': case 'B': case 'C': case 'S': case 'I': {
            jint v = va_arg(*ap, jint);
            return t == 'Z' ? j_box_Z(v) : t == 'B' ? j_box_B(v) : t == 'C' ? j_box_C(v) : t == 'S' ? j_box_S(v) : j_box_I(v);
        }
        case 'J': return j_box_J(va_arg(*ap, jlong));
        case 'F': return j_box_F((jfloat)va_arg(*ap, double));
        case 'D': return j_box_D(va_arg(*ap, double));
        default: return va_arg(*ap, jref);
    }
}
static jref call(jref obj, jmid *id, int nonvirtual, va_list *ap, const jvalue_ *av) {
    if (!id) { j_throw_npe(); return 0; }
    const char *d = id->m->desc + 1;
    jint n = 0;
    for (const char *q = d; next_param(&q); ) n++;
    jref args = j_anewarray(&CLASS_java_lang_Object, n);
    for (jint i = 0; i < n; i++) *j_aref(args, i) = box_arg(next_param(&d), ap, av, i);
    void *fn = id->m->fn;
    int is_static = (id->m->access & 0x0008) != 0;
    if (!is_static && !nonvirtual && strcmp(id->m->name, "<init>") != 0) {
        if (!obj) { j_throw_npe(); return 0; }
        void *v = j_vfind_opt(obj->cls, id->m->name, id->m->desc);
        if (v) fn = v;
    }
    if (!fn) { j_throw_class(&CLASS_java_lang_AbstractMethodError, id->m->name); return 0; }
    if (!id->m->invoke) return generic_invoke(id->m, fn, obj, args);
    return id->m->invoke(fn, is_static ? 0 : obj, args);
}
/* the result back from its box (0 with an exception pending) */
#define UNBOX(T, r, k) (J_EXC || !(r) ? (T)0 : (T)j_unbox_##k(r))

#define CALL_FAMILY(Name, T, K)                                                                     \
static T Call##Name##Method(void *e, jref o, jmid *id, ...) {                                     \
    (void)e; va_list ap; va_start(ap, id); jref r = call(o, id, 0, &ap, NULL); va_end(ap); return UNBOX(T, r, K); } \
static T Call##Name##MethodV(void *e, jref o, jmid *id, va_list ap) {                             \
    (void)e; va_list c; va_copy(c, ap); jref r = call(o, id, 0, &c, NULL); va_end(c); return UNBOX(T, r, K); } \
static T Call##Name##MethodA(void *e, jref o, jmid *id, const jvalue_ *a) {                       \
    (void)e; jref r = call(o, id, 0, NULL, a); return UNBOX(T, r, K); }                              \
static T CallNonvirtual##Name##Method(void *e, jref o, jref c, jmid *id, ...) {                   \
    (void)e; (void)c; va_list ap; va_start(ap, id); jref r = call(o, id, 1, &ap, NULL); va_end(ap); return UNBOX(T, r, K); } \
static T CallNonvirtual##Name##MethodV(void *e, jref o, jref c, jmid *id, va_list ap) {           \
    (void)e; (void)c; va_list cp; va_copy(cp, ap); jref r = call(o, id, 1, &cp, NULL); va_end(cp); return UNBOX(T, r, K); } \
static T CallNonvirtual##Name##MethodA(void *e, jref o, jref c, jmid *id, const jvalue_ *a) {     \
    (void)e; (void)c; jref r = call(o, id, 1, NULL, a); return UNBOX(T, r, K); }                     \
static T CallStatic##Name##Method(void *e, jref c, jmid *id, ...) {                               \
    (void)e; (void)c; va_list ap; va_start(ap, id); jref r = call(0, id, 0, &ap, NULL); va_end(ap); return UNBOX(T, r, K); } \
static T CallStatic##Name##MethodV(void *e, jref c, jmid *id, va_list ap) {                       \
    (void)e; (void)c; va_list cp; va_copy(cp, ap); jref r = call(0, id, 0, &cp, NULL); va_end(cp); return UNBOX(T, r, K); } \
static T CallStatic##Name##MethodA(void *e, jref c, jmid *id, const jvalue_ *a) {                 \
    (void)e; (void)c; jref r = call(0, id, 0, NULL, a); return UNBOX(T, r, K); }
static jref unbox_ref(jref r) { return r; }
#define j_unbox_REF(r) unbox_ref(r)
CALL_FAMILY(Object, jref, REF)
CALL_FAMILY(Boolean, jboolean_, Z)
CALL_FAMILY(Byte, jbyte, B)
CALL_FAMILY(Char, jchar, C)
CALL_FAMILY(Short, jshort, S)
CALL_FAMILY(Int, jint, I)
CALL_FAMILY(Long, jlong, J)
CALL_FAMILY(Float, jfloat, F)
CALL_FAMILY(Double, jdouble, D)
static void CallVoidMethod(void *e, jref o, jmid *id, ...) { (void)e; va_list ap; va_start(ap, id); call(o, id, 0, &ap, NULL); va_end(ap); }
static void CallVoidMethodV(void *e, jref o, jmid *id, va_list ap) { (void)e; va_list c; va_copy(c, ap); call(o, id, 0, &c, NULL); va_end(c); }
static void CallVoidMethodA(void *e, jref o, jmid *id, const jvalue_ *a) { (void)e; call(o, id, 0, NULL, a); }
static void CallNonvirtualVoidMethod(void *e, jref o, jref c, jmid *id, ...) { (void)e; (void)c; va_list ap; va_start(ap, id); call(o, id, 1, &ap, NULL); va_end(ap); }
static void CallNonvirtualVoidMethodV(void *e, jref o, jref c, jmid *id, va_list ap) { (void)e; (void)c; va_list cp; va_copy(cp, ap); call(o, id, 1, &cp, NULL); va_end(cp); }
static void CallNonvirtualVoidMethodA(void *e, jref o, jref c, jmid *id, const jvalue_ *a) { (void)e; (void)c; call(o, id, 1, NULL, a); }
static void CallStaticVoidMethod(void *e, jref c, jmid *id, ...) { (void)e; (void)c; va_list ap; va_start(ap, id); call(0, id, 0, &ap, NULL); va_end(ap); }
static void CallStaticVoidMethodV(void *e, jref c, jmid *id, va_list ap) { (void)e; (void)c; va_list cp; va_copy(cp, ap); call(0, id, 0, &cp, NULL); va_end(cp); }
static void CallStaticVoidMethodA(void *e, jref c, jmid *id, const jvalue_ *a) { (void)e; (void)c; call(0, id, 0, NULL, a); }

static jref AllocObject(void *e, jref c) {
    (void)e; const jrefl_class *r = j_refl_of(cls_of(c));
    if (r && r->clinit) { r->clinit(); if (J_EXC) return 0; }
    return j_new(cls_of(c));
}
static jref NewObject(void *e, jref c, jmid *id, ...) {
    jref o = AllocObject(e, c); if (!o) return 0;
    va_list ap; va_start(ap, id); call(o, id, 1, &ap, NULL); va_end(ap);
    return J_EXC ? 0 : o;
}
static jref NewObjectV(void *e, jref c, jmid *id, va_list ap) {
    jref o = AllocObject(e, c); if (!o) return 0;
    va_list cp; va_copy(cp, ap); call(o, id, 1, &cp, NULL); va_end(cp);
    return J_EXC ? 0 : o;
}
static jref NewObjectA(void *e, jref c, jmid *id, const jvalue_ *a) {
    jref o = AllocObject(e, c); if (!o) return 0;
    call(o, id, 1, NULL, a);
    return J_EXC ? 0 : o;
}

/* ---- fields --------------------------------------------------------------------------- */
#define FIELD_FAMILY(Name, T)                                                                         \
static T Get##Name##Field(void *e, jref o, const jfield_info *f) { (void)e; return *(T *)((char *)o + f->off); } \
static void Set##Name##Field(void *e, jref o, const jfield_info *f, T v) { (void)e; *(T *)((char *)o + f->off) = v; } \
static T GetStatic##Name##Field(void *e, jref c, const jfield_info *f) { (void)e; (void)c; return *(T *)f->addr; } \
static void SetStatic##Name##Field(void *e, jref c, const jfield_info *f, T v) { (void)e; (void)c; *(T *)f->addr = v; }
FIELD_FAMILY(Object, jref)
FIELD_FAMILY(Boolean, jboolean_)
FIELD_FAMILY(Byte, jbyte)
FIELD_FAMILY(Char, jchar)
FIELD_FAMILY(Short, jshort)
FIELD_FAMILY(Int, jint)
FIELD_FAMILY(Long, jlong)
FIELD_FAMILY(Float, jfloat)
FIELD_FAMILY(Double, jdouble)

/* ---- exceptions ---------------------------------------------------------------------------- */
static jint Throw(void *e, jref t) { (void)e; j_throw(t); return 0; }
static jint ThrowNew(void *e, jref c, const char *msg) {
    (void)e;
    if (!c) { j_throw_npe(); return -1; }
    j_throw_class(cls_of(c), msg);
    return 0;
}
static jref ExceptionOccurred(void *e) { (void)e; return J_EXC; }
static void ExceptionDescribe(void *e) { (void)e; if (J_EXC) j_uncaught_report(); }
static void ExceptionClear(void *e) { (void)e; J_EXC = NULL; }
static uint8_t ExceptionCheck(void *e) { (void)e; return J_EXC != NULL; }
static void FatalError(void *e, const char *msg) { (void)e; j_fatal(msg); }

/* ---- references ------------------------------------------------------------------------------- */
static jref g_globals;               /* an Object[] the collector sees through this static */
static jint g_nglobals;
static jref NewGlobalRef(void *e, jref o) {
    (void)e;
    if (!o) return 0;
    j_rt_lock();
    if (!g_globals || g_nglobals == j_arraylength(g_globals)) {
        jint n = g_globals ? j_arraylength(g_globals) * 2 : 256;
        jref a = j_anewarray(&CLASS_java_lang_Object, n);
        for (jint i = 0; i < g_nglobals; i++) *j_aref(a, i) = *j_aref(g_globals, i);
        g_globals = a;
    }
    *j_aref(g_globals, g_nglobals++) = o;
    j_rt_unlock();
    return o;
}
static void DeleteGlobalRef(void *e, jref o) {
    (void)e;
    j_rt_lock();
    for (jint i = g_nglobals - 1; i >= 0; i--)
        if (*j_aref(g_globals, i) == o) { *j_aref(g_globals, i) = *j_aref(g_globals, g_nglobals - 1); g_nglobals--; break; }
    j_rt_unlock();
}
static void DeleteLocalRef(void *e, jref o) { (void)e; (void)o; }
static jref NewLocalRef(void *e, jref o) { (void)e; return o; }
static jint EnsureLocalCapacity(void *e, jint n) { (void)e; (void)n; return 0; }
static jint PushLocalFrame(void *e, jint n) { (void)e; (void)n; return 0; }
static jref PopLocalFrame(void *e, jref r) { (void)e; return r; }
static jint GetObjectRefType(void *e, jref o) { (void)e; return o ? 1 : 0; }

/* ---- strings ---------------------------------------------------------------------------------- */
static jref NewString(void *e, const jchar *c, jint n) { (void)e; return j_string_from_chars(c, n); }
static jint GetStringLength(void *e, jref s) { (void)e; return j_string_length(s); }
static const jchar *GetStringChars(void *e, jref s, jboolean_ *copy) {
    (void)e; if (copy) *copy = 0; return ((StringObj *)s)->chars;   /* strings never move */
}
static void ReleaseStringChars(void *e, jref s, const jchar *c) { (void)e; (void)s; (void)c; }
static jref NewStringUTF(void *e, const char *u) { (void)e; return u ? j_string_from_utf8(u, -1) : 0; }
static jint GetStringUTFLength(void *e, jref s) { (void)e; char *c = j_string_to_cstr(s); jint n = (jint)strlen(c); free(c); return n; }
static const char *GetStringUTFChars(void *e, jref s, jboolean_ *copy) { (void)e; if (copy) *copy = 1; return j_string_to_cstr(s); }
static void ReleaseStringUTFChars(void *e, jref s, const char *c) { (void)e; (void)s; free((void *)c); }
static void GetStringRegion(void *e, jref s, jint start, jint len, jchar *buf) {
    (void)e; memcpy(buf, ((StringObj *)s)->chars + start, (size_t)len * sizeof(jchar));
}
static void GetStringUTFRegion(void *e, jref s, jint start, jint len, char *buf) {
    (void)e;
    jref sub = j_string_from_chars(((StringObj *)s)->chars + start, len);
    char *c = j_string_to_cstr(sub);
    strcpy(buf, c);
    free(c);
}

/* ---- arrays ------------------------------------------------------------------------------------- */
static jint GetArrayLength(void *e, jref a) { (void)e; return j_arraylength(a); }
static jref NewObjectArray(void *e, jint n, jref c, jref init) {
    (void)e;
    jref a = j_anewarray(cls_of(c), n);
    for (jint i = 0; a && i < n; i++) *j_aref(a, i) = init;
    return a;
}
static jref GetObjectArrayElement(void *e, jref a, jint i) { (void)e; jref *p = j_aref(a, i); return p ? *p : 0; }
static void SetObjectArrayElement(void *e, jref a, jint i, jref v) { (void)e; jref *p = j_aref(a, i); if (p) *p = v; }
/* elements are the array's own storage: arrays never move */
static void *elems(jref a, jboolean_ *copy) { if (copy) *copy = 0; return J_ARRDATA(a); }
static void release_elems(void *e, jref a, void *p, jint mode) { (void)e; (void)a; (void)p; (void)mode; }
static void region(jref a, jint start, jint len, void *buf, int set) {
    ArrayObj *ar = (ArrayObj *)a;
    if (start < 0 || len < 0 || start + len > ar->length) { J_AIOOBE(start); return; }
    char *at = (char *)J_ARRDATA(a) + (size_t)start * ar->elem_size;
    if (set) memcpy(at, buf, (size_t)len * ar->elem_size); else memcpy(buf, at, (size_t)len * ar->elem_size);
}
#define ARRAY_FAMILY(Name, AT)                                                                    \
static jref New##Name##Array(void *e, jint n) { (void)e; return j_newarray(AT, n); }              \
static void *Get##Name##ArrayElements(void *e, jref a, jboolean_ *c) { (void)e; return elems(a, c); } \
static void Get##Name##ArrayRegion(void *e, jref a, jint s, jint n, void *b) { (void)e; region(a, s, n, b, 0); } \
static void Set##Name##ArrayRegion(void *e, jref a, jint s, jint n, const void *b) { (void)e; region(a, s, n, (void *)b, 1); }
ARRAY_FAMILY(Boolean, J_AT_Z)
ARRAY_FAMILY(Byte, J_AT_B)
ARRAY_FAMILY(Char, J_AT_C)
ARRAY_FAMILY(Short, J_AT_S)
ARRAY_FAMILY(Int, J_AT_I)
ARRAY_FAMILY(Long, J_AT_J)
ARRAY_FAMILY(Float, J_AT_F)
ARRAY_FAMILY(Double, J_AT_D)
static void *GetPrimitiveArrayCritical(void *e, jref a, jboolean_ *c) { (void)e; return elems(a, c); }
static const jchar *GetStringCritical(void *e, jref s, jboolean_ *c) { return GetStringChars(e, s, c); }

/* ---- monitors, VM ---------------------------------------------------------------------------------- */
static jint MonitorEnter(void *e, jref o) { (void)e; j_monitor_enter(o); return J_EXC ? -1 : 0; }
static jint MonitorExit(void *e, jref o) { (void)e; j_monitor_exit(o); return J_EXC ? -1 : 0; }
static jint GetJavaVM(void *e, void **vm) { (void)e; *vm = (void *)&g_vm; return 0; }

/* ---- direct buffers: the classlib's ByteBuffer is a byte[] `hb` from `offset` ---------------------- */
static jref NewDirectByteBuffer(void *e, void *addr, jlong cap) {
    (void)e; (void)addr; (void)cap;
    j_throw_class(&CLASS_java_lang_UnsupportedOperationException, "NewDirectByteBuffer over foreign memory");
    return 0;
}
static void *GetDirectBufferAddress(void *e, jref b) {
    (void)e;
    if (!b) return NULL;
    const jfield_info *hb = j_find_field(b->cls, "hb"), *off = j_find_field(b->cls, "offset");
    if (!hb || !off) return NULL;
    jref arr = *(jref *)((char *)b + hb->off);
    return arr ? (char *)J_ARRDATA(arr) + *(jint *)((char *)b + off->off) : NULL;
}
static jlong GetDirectBufferCapacity(void *e, jref b) {
    (void)e;
    const jfield_info *cap = b ? j_find_field(b->cls, "capacity") : NULL;
    return cap ? *(jint *)((char *)b + cap->off) : -1;
}

/* ---- natives: RegisterNatives, and the program's own Java_* exports ---------------------------------- */
typedef struct bound { struct bound *next; const jclass *cls; char *name, *sig; void *fn; } bound;
static bound *g_bound;
static jint RegisterNatives(void *e, jref c, const native_method_ *m, jint n) {
    (void)e;
    j_rt_lock();
    for (jint i = 0; i < n; i++) {
        bound *b = (bound *)calloc(1, sizeof *b);
        b->cls = cls_of(c);
        b->name = (char *)malloc(strlen(m[i].name) + 1); strcpy(b->name, m[i].name);
        b->sig = (char *)malloc(strlen(m[i].signature) + 1); strcpy(b->sig, m[i].signature);
        b->fn = m[i].fnPtr;
        b->next = g_bound; g_bound = b;
    }
    j_rt_unlock();
    return 0;
}
static jint UnregisterNatives(void *e, jref c) {
    (void)e;
    j_rt_lock();
    for (bound *b = g_bound; b; b = b->next) if (b->cls == cls_of(c)) b->fn = NULL;
    j_rt_unlock();
    return 0;
}

static void *self_symbol(const char *name) {
#ifdef _WIN32
    return GetProcAddress(GetModuleHandleA(NULL), name);
#else
    return dlsym(RTLD_DEFAULT, name);
#endif
}
/* JNI name mangling: '/' -> '_', '_' -> "_1", ';' -> "_2", '[' -> "_3",
 * non-ASCII -> "_0xxxx" */
static void mangle(char *out, size_t n, const char *s, int stop_at_paren) {
    size_t at = strlen(out);
    for (; *s && !(stop_at_paren && *s == ')'); s++) {
        char b[8];
        unsigned char c = (unsigned char)*s;
        if (c == '/') snprintf(b, sizeof b, "_");
        else if (c == '_') snprintf(b, sizeof b, "_1");
        else if (c == ';') snprintf(b, sizeof b, "_2");
        else if (c == '[') snprintf(b, sizeof b, "_3");
        else if (c == '(') continue;
        else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')) { b[0] = (char)c; b[1] = 0; }
        else snprintf(b, sizeof b, "_0%04x", c);
        size_t l = strlen(b);
        if (at + l + 1 >= n) break;
        memcpy(out + at, b, l + 1);
        at += l;
    }
}
/* the implementation of a native method, or NULL */
void *j_jni_bind(const jclass *cls, const char *name, const char *desc) {
    j_rt_lock();
    for (bound *b = g_bound; b; b = b->next)
        if (b->cls == cls && b->fn && !strcmp(b->name, name) && !strcmp(b->sig, desc)) { j_rt_unlock(); return b->fn; }
    j_rt_unlock();
    char sym[1024] = "Java_";
    mangle(sym, sizeof sym, cls->name, 0);
    strcat(sym, "_");
    mangle(sym, sizeof sym, name, 0);
    void *fn = self_symbol(sym);
    if (!fn) {
        strcat(sym, "__");
        mangle(sym, sizeof sym, desc, 1);
        fn = self_symbol(sym);
    }
    return fn;
}

/* System.loadLibrary: a statically linked library's JNI_OnLoad_<name> */
int j_jni_load_library(const char *name) {
    char sym[300];
    snprintf(sym, sizeof sym, "JNI_OnLoad_%s", name);
    typedef jint (*onload_fn)(void *vm, void *reserved);
    onload_fn f = (onload_fn)self_symbol(sym);
    if (!f) return 0;
    j_jni_env();
    f((void *)&g_vm, NULL);
    return 1;
}

/* ---- JavaVM ------------------------------------------------------------------------------------------- */
static jint vm_GetEnv(void *vm, void **penv, jint version) { (void)vm; (void)version; *penv = j_jni_env(); return 0; }
static jint vm_Attach(void *vm, void **penv, void *args) {
    (void)vm; (void)args;
    j_threads_init();      /* ponytail: a foreign thread isn't registered with the collector */
    *penv = j_jni_env();
    return 0;
}
static jint vm_Detach(void *vm) { (void)vm; return 0; }
static jint vm_Destroy(void *vm) { (void)vm; return 0; }

/* ---- the table ----------------------------------------------------------------------------------------- */
#define SET(n) g_env_table[JS_##n] = (void *)&n
#define SET_TYPED(Name) \
    g_env_table[JS_Call##Name##Method] = (void *)&Call##Name##Method;  \
    g_env_table[JS_Call##Name##MethodV] = (void *)&Call##Name##MethodV; \
    g_env_table[JS_Call##Name##MethodA] = (void *)&Call##Name##MethodA; \
    g_env_table[JS_CallNonvirtual##Name##Method] = (void *)&CallNonvirtual##Name##Method;   \
    g_env_table[JS_CallNonvirtual##Name##MethodV] = (void *)&CallNonvirtual##Name##MethodV; \
    g_env_table[JS_CallNonvirtual##Name##MethodA] = (void *)&CallNonvirtual##Name##MethodA; \
    g_env_table[JS_CallStatic##Name##Method] = (void *)&CallStatic##Name##Method;   \
    g_env_table[JS_CallStatic##Name##MethodV] = (void *)&CallStatic##Name##MethodV; \
    g_env_table[JS_CallStatic##Name##MethodA] = (void *)&CallStatic##Name##MethodA
#define SET_FIELD(Name) \
    g_env_table[JS_Get##Name##Field] = (void *)&Get##Name##Field; g_env_table[JS_Set##Name##Field] = (void *)&Set##Name##Field; \
    g_env_table[JS_GetStatic##Name##Field] = (void *)&GetStatic##Name##Field; g_env_table[JS_SetStatic##Name##Field] = (void *)&SetStatic##Name##Field
#define SET_ARRAY(Name) \
    g_env_table[JS_New##Name##Array] = (void *)&New##Name##Array; \
    g_env_table[JS_Get##Name##ArrayElements] = (void *)&Get##Name##ArrayElements; \
    g_env_table[JS_Release##Name##ArrayElements] = (void *)&release_elems; \
    g_env_table[JS_Get##Name##ArrayRegion] = (void *)&Get##Name##ArrayRegion; \
    g_env_table[JS_Set##Name##ArrayRegion] = (void *)&Set##Name##ArrayRegion

static void stub_any(void) { j_fatal("an unimplemented JNI function was called (see tools/gen_jni.py for the slot names)"); }

void *j_jni_env(void) {
    static int done;
    if (done) return (void *)&g_env;
    j_rt_lock();
    if (!done) {
        for (int i = 0; i < JS_COUNT; i++) g_env_table[i] = (void *)&stub_any;
        SET(GetVersion); SET(FindClass); SET(GetSuperclass); SET(IsAssignableFrom);
        SET(Throw); SET(ThrowNew); SET(ExceptionOccurred); SET(ExceptionDescribe); SET(ExceptionClear); SET(FatalError);
        SET(PushLocalFrame); SET(PopLocalFrame); SET(NewGlobalRef); SET(DeleteGlobalRef); SET(DeleteLocalRef);
        SET(IsSameObject); SET(NewLocalRef); SET(EnsureLocalCapacity); SET(AllocObject);
        SET(NewObject); SET(NewObjectV); SET(NewObjectA); SET(GetObjectClass); SET(IsInstanceOf); SET(GetMethodID);
        SET_TYPED(Object); SET_TYPED(Boolean); SET_TYPED(Byte); SET_TYPED(Char); SET_TYPED(Short);
        SET_TYPED(Int); SET_TYPED(Long); SET_TYPED(Float); SET_TYPED(Double); SET_TYPED(Void);
        SET(GetFieldID); SET(GetStaticMethodID); SET(GetStaticFieldID);
        SET_FIELD(Object); SET_FIELD(Boolean); SET_FIELD(Byte); SET_FIELD(Char); SET_FIELD(Short);
        SET_FIELD(Int); SET_FIELD(Long); SET_FIELD(Float); SET_FIELD(Double);
        SET(NewString); SET(GetStringLength); SET(GetStringChars); SET(ReleaseStringChars); SET(NewStringUTF);
        SET(GetStringUTFLength); SET(GetStringUTFChars); SET(ReleaseStringUTFChars); SET(GetArrayLength);
        SET(NewObjectArray); SET(GetObjectArrayElement); SET(SetObjectArrayElement);
        SET_ARRAY(Boolean); SET_ARRAY(Byte); SET_ARRAY(Char); SET_ARRAY(Short);
        SET_ARRAY(Int); SET_ARRAY(Long); SET_ARRAY(Float); SET_ARRAY(Double);
        SET(RegisterNatives); SET(UnregisterNatives); SET(MonitorEnter); SET(MonitorExit); SET(GetJavaVM);
        SET(GetStringRegion); SET(GetStringUTFRegion); SET(GetPrimitiveArrayCritical);
        g_env_table[JS_ReleasePrimitiveArrayCritical] = (void *)&release_elems;
        SET(GetStringCritical); g_env_table[JS_ReleaseStringCritical] = (void *)&ReleaseStringChars;
        g_env_table[JS_NewWeakGlobalRef] = (void *)&NewGlobalRef;
        g_env_table[JS_DeleteWeakGlobalRef] = (void *)&DeleteGlobalRef;
        SET(ExceptionCheck); SET(NewDirectByteBuffer); SET(GetDirectBufferAddress); SET(GetDirectBufferCapacity);
        SET(GetObjectRefType);
        g_vm_table[JV_DestroyJavaVM] = (void *)&vm_Destroy;
        g_vm_table[JV_AttachCurrentThread] = (void *)&vm_Attach;
        g_vm_table[JV_DetachCurrentThread] = (void *)&vm_Detach;
        g_vm_table[JV_GetEnv] = (void *)&vm_GetEnv;
        g_vm_table[JV_AttachCurrentThreadAsDaemon] = (void *)&vm_Attach;
        done = 1;
    }
    j_rt_unlock();
    return (void *)&g_env;
}
