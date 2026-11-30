/*
 * varhandle.c -- java.lang.invoke.VarHandle for fields and array elements,
 * and the MethodHandles.Lookup calls that make them.
 *
 * VarHandle's access methods are signature-polymorphic, so the lifter
 * lowers each call (translate.py, _gen_varhandle): j_vh_addr() turns the
 * handle and its coordinates (none for a static field, the object for an
 * instance field, array + index for an element) into an address, and a
 * j_vh_<op>_<type> helper does the access. Reads and writes are volatile
 * (a fence after each write); read-modify-writes are atomic (compiler
 * builtins, or the runtime lock where there are none).
 * ponytail: every access mode is the strongest one (volatile); no
 * MethodHandle (findVirtual and friends), no memory-segment handles.
 */
#include "jvm/runtime.h"
#include <stdio.h>

typedef struct VarHandleObj {
    jobject hdr;
    int kind;                   /* 0 static field, 1 instance field, 2 array element */
    uint32_t off;
    void *addr;
    const jclass *owner;        /* instance fields: the declaring class */
} VarHandleObj;
extern const jclass CLASS_java_lang_invoke_VarHandle, CLASS_java_lang_invoke_MethodHandles_S_Lookup;
extern const jclass CLASS_java_lang_UnsupportedOperationException, CLASS_java_lang_NoSuchFieldException;

static jobject g_lookup;        /* the one Lookup (no access checks) */
jref m_java_lang_invoke_MethodHandles__lookup____Ljava_lang_invoke_MethodHandles_S_Lookup(void) {
    g_lookup.cls = &CLASS_java_lang_invoke_MethodHandles_S_Lookup;
    return &g_lookup;
}
jref m_java_lang_invoke_MethodHandles__privateLookupIn__Ljava_lang_ClassLjava_lang_invoke_MethodHandles_S_Lookup__Ljava_lang_invoke_MethodHandles_S_Lookup(jref c, jref l) {
    (void)c; (void)l;
    return m_java_lang_invoke_MethodHandles__lookup____Ljava_lang_invoke_MethodHandles_S_Lookup();
}

static jref find(jref self, jref cls, jref name, jref type, int is_static) {
    (void)self; (void)type;
    if (!cls || !name) { j_throw_npe(); return 0; }
    const jclass *c = ((ClassObj *)cls)->target;
    char *n = j_string_to_cstr(name);
    const jfield_info *f = j_find_field(c, n);
    if (!f || (f->addr != NULL) != is_static) {
        char m[300];
        snprintf(m, sizeof m, "no %s field %s in %s", is_static ? "static" : "instance", n, c->name);
        free(n);
        j_throw_class(&CLASS_java_lang_NoSuchFieldException, m);
        return 0;
    }
    free(n);
    if (is_static) {
        const jrefl_class *r = j_refl_of(f->cls);
        if (r && r->clinit) { r->clinit(); if (J_EXC) return 0; }
    }
    VarHandleObj *v = (VarHandleObj *)j_new(&CLASS_java_lang_invoke_VarHandle);
    v->kind = is_static ? 0 : 1;
    v->off = f->off;
    v->addr = f->addr;
    v->owner = f->cls;
    return (jref)v;
}
jref m_java_lang_invoke_MethodHandles_S_Lookup__findVarHandle__Ljava_lang_ClassLjava_lang_StringLjava_lang_Class__Ljava_lang_invoke_VarHandle(jref s, jref c, jref n, jref t) {
    return find(s, c, n, t, 0);
}
jref m_java_lang_invoke_MethodHandles_S_Lookup__findStaticVarHandle__Ljava_lang_ClassLjava_lang_StringLjava_lang_Class__Ljava_lang_invoke_VarHandle(jref s, jref c, jref n, jref t) {
    return find(s, c, n, t, 1);
}
jref m_java_lang_invoke_MethodHandles__arrayElementVarHandle__Ljava_lang_Class__Ljava_lang_invoke_VarHandle(jref cls) {
    (void)cls;
    VarHandleObj *v = (VarHandleObj *)j_new(&CLASS_java_lang_invoke_VarHandle);
    v->kind = 2;
    return (jref)v;
}
static jref with_exact(jref self) { return self; }

void m_java_lang_invoke_VarHandle__fullFence____V(void) { J_FENCE(); }
void m_java_lang_invoke_VarHandle__acquireFence____V(void) { J_FENCE(); }
void m_java_lang_invoke_VarHandle__releaseFence____V(void) { J_FENCE(); }
void m_java_lang_invoke_VarHandle__loadLoadFence____V(void) { J_FENCE(); }
void m_java_lang_invoke_VarHandle__storeStoreFence____V(void) { J_FENCE(); }

/* the address a lowered access works on; NULL with an exception pending */
void *j_vh_addr(jref vh, jref c0, jint c1, int shape) {
    if (!vh) { j_throw_npe(); return NULL; }
    VarHandleObj *v = (VarHandleObj *)vh;
    if (shape == 0 && v->kind == 0) return v->addr;
    if (shape == 1 && v->kind == 1) {
        if (!c0) { j_throw_npe(); return NULL; }
        if (!j_is_subclass(c0->cls, v->owner)) {
            j_throw_class(&CLASS_java_lang_ClassCastException, "VarHandle receiver of the wrong class");
            return NULL;
        }
        return (char *)c0 + v->off;
    }
    if (shape == 2 && v->kind == 2) {
        if (!c0) { j_throw_npe(); return NULL; }
        ArrayObj *a = (ArrayObj *)c0;
        if (c1 < 0 || c1 >= a->length) { J_AIOOBE(c1); return NULL; }
        return (char *)J_ARRDATA(a) + (size_t)c1 * a->elem_size;
    }
    j_throw_class(&CLASS_java_lang_UnsupportedOperationException, "VarHandle shape not supported");
    return NULL;
}

/* ---- the accesses, per value type ------------------------------------------------ */
#if defined(__GNUC__) || defined(__clang__)
#define CAS(p, e, n)  __atomic_compare_exchange_n((p), &(e), (n), 0, __ATOMIC_SEQ_CST, __ATOMIC_SEQ_CST)
#define XCHG(p, n)    __atomic_exchange_n((p), (n), __ATOMIC_SEQ_CST)
#define ATOMIC_BUILTINS 1
#else
#define ATOMIC_BUILTINS 0
#endif

/* T: the C type stored; U: the same-size integer used for CAS and bits */
#define VH_OPS(K, T, U)                                                                  \
T j_vh_get_##K(void *p) { T v; U u = *(volatile U *)p; memcpy(&v, &u, sizeof v); return v; } \
void j_vh_set_##K(void *p, T v) { U u; memcpy(&u, &v, sizeof u); *(volatile U *)p = u; J_FENCE(); } \
T j_vh_cax_##K(void *p, T e, T n) {         /* compareAndExchange: the old value */    \
    U ue, un; memcpy(&ue, &e, sizeof ue); memcpy(&un, &n, sizeof un);                     \
    U old;                                                                                \
    if (ATOMIC_BUILTINS) { old = ue; CAS_OR_LOCK(U, p, old, un); }                        \
    else { j_rt_lock(); old = *(U *)p; if (old == ue) *(U *)p = un; j_rt_unlock(); }      \
    T r; memcpy(&r, &old, sizeof r); return r;                                            \
}                                                                                         \
jint j_vh_cas_##K(void *p, T e, T n) {                                                    \
    U ue, un; memcpy(&ue, &e, sizeof ue); memcpy(&un, &n, sizeof un);                     \
    T o = j_vh_cax_##K(p, e, n); U uo; memcpy(&uo, &o, sizeof uo); (void)un;             \
    return uo == ue;                                                                      \
}                                                                                         \
T j_vh_gas_##K(void *p, T n) {             /* getAndSet */                               \
    for (;;) { T o = j_vh_get_##K(p); if (j_vh_cas_##K(p, o, n)) return o; }              \
}
#if ATOMIC_BUILTINS
#define CAS_OR_LOCK(U, p, old, un) __atomic_compare_exchange_n((U *)(p), &(old), (un), 0, __ATOMIC_SEQ_CST, __ATOMIC_SEQ_CST)
#else
#define CAS_OR_LOCK(U, p, old, un) ((void)0)
#endif
VH_OPS(Z, jbyte, uint8_t)
VH_OPS(B, jbyte, uint8_t)
VH_OPS(C, jchar, uint16_t)
VH_OPS(S, jshort, uint16_t)
VH_OPS(I, jint, uint32_t)
VH_OPS(J, jlong, uint64_t)
VH_OPS(F, jfloat, uint32_t)
VH_OPS(D, jdouble, uint64_t)
VH_OPS(L, jref, uintptr_t)

/* getAndAdd / getAndBitwise{Or,And,Xor} for the integer types (and add for F/D) */
#define VH_ARITH(K, T)                                                                   \
T j_vh_gaa_##K(void *p, T d) { for (;;) { T o = j_vh_get_##K(p); if (j_vh_cas_##K(p, o, (T)(o + d))) return o; } } \
T j_vh_gor_##K(void *p, T d) { for (;;) { T o = j_vh_get_##K(p); if (j_vh_cas_##K(p, o, (T)(o | d))) return o; } } \
T j_vh_gand_##K(void *p, T d) { for (;;) { T o = j_vh_get_##K(p); if (j_vh_cas_##K(p, o, (T)(o & d))) return o; } } \
T j_vh_gxor_##K(void *p, T d) { for (;;) { T o = j_vh_get_##K(p); if (j_vh_cas_##K(p, o, (T)(o ^ d))) return o; } }
VH_ARITH(Z, jbyte)
VH_ARITH(B, jbyte)
VH_ARITH(C, jchar)
VH_ARITH(S, jshort)
VH_ARITH(I, jint)
VH_ARITH(J, jlong)
jfloat j_vh_gaa_F(void *p, jfloat d) { for (;;) { jfloat o = j_vh_get_F(p); if (j_vh_cas_F(p, o, o + d)) return o; } }
jdouble j_vh_gaa_D(void *p, jdouble d) { for (;;) { jdouble o = j_vh_get_D(p); if (j_vh_cas_D(p, o, o + d)) return o; } }

#define M(n, d, f) { n, d, (void *)&f }
static const jmethod T_VarHandle[] = {
    M("withInvokeExactBehavior", "()Ljava/lang/invoke/VarHandle;", with_exact),
    M("withInvokeBehavior", "()Ljava/lang/invoke/VarHandle;", with_exact),
};
const jclass CLASS_java_lang_invoke_VarHandle = { "java/lang/invoke/VarHandle", &CLASS_java_lang_Object,
    sizeof(VarHandleObj), T_VarHandle, (uint32_t)(sizeof T_VarHandle / sizeof T_VarHandle[0]), 0, 0, 0, 0, 0, 0 };
static const jmethod T_Lookup[] = {
    M("findVarHandle", "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/invoke/VarHandle;",
      m_java_lang_invoke_MethodHandles_S_Lookup__findVarHandle__Ljava_lang_ClassLjava_lang_StringLjava_lang_Class__Ljava_lang_invoke_VarHandle),
    M("findStaticVarHandle", "(Ljava/lang/Class;Ljava/lang/String;Ljava/lang/Class;)Ljava/lang/invoke/VarHandle;",
      m_java_lang_invoke_MethodHandles_S_Lookup__findStaticVarHandle__Ljava_lang_ClassLjava_lang_StringLjava_lang_Class__Ljava_lang_invoke_VarHandle),
};
const jclass CLASS_java_lang_invoke_MethodHandles_S_Lookup = { "java/lang/invoke/MethodHandles$Lookup", &CLASS_java_lang_Object,
    sizeof(jobject), T_Lookup, (uint32_t)(sizeof T_Lookup / sizeof T_Lookup[0]), 0, 0, 0, 0, 0, 0 };
