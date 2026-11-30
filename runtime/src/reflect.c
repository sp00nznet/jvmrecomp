/*
 * reflect.c -- reflection by name over the lifter's field metadata
 * (generated _fields.c), and the field updaters built on it
 * (AtomicLongFieldUpdater, AtomicIntegerFieldUpdater,
 * AtomicReferenceFieldUpdater). Their read-modify-writes hold the runtime
 * lock (ponytail: one lock for all of them; CPU atomics when profiling asks).
 */
#include "jvm/runtime.h"
#include <stdio.h>


const jfield_info *j_find_field(const jclass *cls, const char *name) {
    for (const jclass *c = cls; c; c = c->super)
        for (const jfield_info *f = j_fields; f->cls; f++)
            if (f->cls == c && strcmp(f->name, name) == 0) return f;
    return 0;
}

typedef struct UpdaterObj { jobject hdr; uint32_t off; } UpdaterObj;
extern const jclass CLASS_java_util_concurrent_atomic_AtomicLongFieldUpdater,
    CLASS_java_util_concurrent_atomic_AtomicIntegerFieldUpdater,
    CLASS_java_util_concurrent_atomic_AtomicReferenceFieldUpdater;

static jref new_updater(const jclass *ucls, jref cls, jref name) {
    if (!cls || !name) { j_throw_npe(); return 0; }
    char *n = j_string_to_cstr(name);
    const jfield_info *f = j_find_field(((ClassObj *)cls)->target, n);
    if (!f || f->addr) {
        char m[200];
        snprintf(m, sizeof m, "no instance field %s", n);
        free(n);
        j_throw_class(&CLASS_java_lang_IllegalArgumentException, m);
        return 0;
    }
    free(n);
    UpdaterObj *u = (UpdaterObj *)j_new(ucls);
    u->off = f->off;
    return (jref)u;
}

#define L_AT(u, o) (*(jlong *)((char *)(o) + ((UpdaterObj *)(u))->off))
#define I_AT(u, o) (*(jint *)((char *)(o) + ((UpdaterObj *)(u))->off))
#define R_AT(u, o) (*(jref *)((char *)(o) + ((UpdaterObj *)(u))->off))

jref m_java_util_concurrent_atomic_AtomicLongFieldUpdater__newUpdater__Ljava_lang_ClassLjava_lang_String__Ljava_util_concurrent_atomic_AtomicLongFieldUpdater(jref c, jref n) {
    return new_updater(&CLASS_java_util_concurrent_atomic_AtomicLongFieldUpdater, c, n);
}
static jlong lu_get(jref u, jref o) { return L_AT(u, o); }
static void lu_set(jref u, jref o, jlong v) { L_AT(u, o) = v; }
static jint lu_cas(jref u, jref o, jlong e, jlong v) { j_rt_lock(); if (L_AT(u, o) != e) { j_rt_unlock(); return 0; } L_AT(u, o) = v; jint r_ = 1; j_rt_unlock(); return r_; }
static jlong lu_getset(jref u, jref o, jlong v) { j_rt_lock(); jlong old = L_AT(u, o); L_AT(u, o) = v; jlong r_ = old; j_rt_unlock(); return r_; }
static jlong lu_getadd(jref u, jref o, jlong d) { j_rt_lock(); jlong old = L_AT(u, o); L_AT(u, o) = old + d; jlong r_ = old; j_rt_unlock(); return r_; }
static jlong lu_addget(jref u, jref o, jlong d) { j_rt_lock(); jlong r_ = L_AT(u, o) += d; j_rt_unlock(); return r_; }
static jlong lu_incget(jref u, jref o) { j_rt_lock(); jlong r_ = ++L_AT(u, o); j_rt_unlock(); return r_; }
static jlong lu_getinc(jref u, jref o) { j_rt_lock(); jlong r_ = L_AT(u, o)++; j_rt_unlock(); return r_; }

jref m_java_util_concurrent_atomic_AtomicIntegerFieldUpdater__newUpdater__Ljava_lang_ClassLjava_lang_String__Ljava_util_concurrent_atomic_AtomicIntegerFieldUpdater(jref c, jref n) {
    return new_updater(&CLASS_java_util_concurrent_atomic_AtomicIntegerFieldUpdater, c, n);
}
static jint iu_get(jref u, jref o) { return I_AT(u, o); }
static void iu_set(jref u, jref o, jint v) { I_AT(u, o) = v; }
static jint iu_cas(jref u, jref o, jint e, jint v) { j_rt_lock(); if (I_AT(u, o) != e) { j_rt_unlock(); return 0; } I_AT(u, o) = v; jint r_ = 1; j_rt_unlock(); return r_; }
static jint iu_getset(jref u, jref o, jint v) { j_rt_lock(); jint old = I_AT(u, o); I_AT(u, o) = v; jint r_ = old; j_rt_unlock(); return r_; }
static jint iu_getadd(jref u, jref o, jint d) { j_rt_lock(); jint old = I_AT(u, o); I_AT(u, o) = old + d; jint r_ = old; j_rt_unlock(); return r_; }
static jint iu_addget(jref u, jref o, jint d) { j_rt_lock(); jint r_ = I_AT(u, o) += d; j_rt_unlock(); return r_; }
static jint iu_incget(jref u, jref o) { j_rt_lock(); jint r_ = ++I_AT(u, o); j_rt_unlock(); return r_; }
static jint iu_getinc(jref u, jref o) { j_rt_lock(); jint r_ = I_AT(u, o)++; j_rt_unlock(); return r_; }

jref m_java_util_concurrent_atomic_AtomicReferenceFieldUpdater__newUpdater__Ljava_lang_ClassLjava_lang_ClassLjava_lang_String__Ljava_util_concurrent_atomic_AtomicReferenceFieldUpdater(jref c, jref vc, jref n) {
    (void)vc;
    return new_updater(&CLASS_java_util_concurrent_atomic_AtomicReferenceFieldUpdater, c, n);
}
static jref ru_get(jref u, jref o) { return R_AT(u, o); }
static void ru_set(jref u, jref o, jref v) { R_AT(u, o) = v; }
static jint ru_cas(jref u, jref o, jref e, jref v) { j_rt_lock(); if (R_AT(u, o) != e) { j_rt_unlock(); return 0; } R_AT(u, o) = v; jint r_ = 1; j_rt_unlock(); return r_; }
static jref ru_getset(jref u, jref o, jref v) { j_rt_lock(); jref old = R_AT(u, o); R_AT(u, o) = v; jref r_ = old; j_rt_unlock(); return r_; }

#define M(n, d, f) { n, d, (void *)&f }
static const jmethod T_LU[] = {
    M("get", "(Ljava/lang/Object;)J", lu_get), M("set", "(Ljava/lang/Object;J)V", lu_set),
    M("lazySet", "(Ljava/lang/Object;J)V", lu_set),
    M("compareAndSet", "(Ljava/lang/Object;JJ)Z", lu_cas), M("weakCompareAndSet", "(Ljava/lang/Object;JJ)Z", lu_cas),
    M("getAndSet", "(Ljava/lang/Object;J)J", lu_getset), M("getAndAdd", "(Ljava/lang/Object;J)J", lu_getadd),
    M("addAndGet", "(Ljava/lang/Object;J)J", lu_addget), M("incrementAndGet", "(Ljava/lang/Object;)J", lu_incget),
    M("getAndIncrement", "(Ljava/lang/Object;)J", lu_getinc),
};
static const jmethod T_IU[] = {
    M("get", "(Ljava/lang/Object;)I", iu_get), M("set", "(Ljava/lang/Object;I)V", iu_set),
    M("lazySet", "(Ljava/lang/Object;I)V", iu_set),
    M("compareAndSet", "(Ljava/lang/Object;II)Z", iu_cas), M("weakCompareAndSet", "(Ljava/lang/Object;II)Z", iu_cas),
    M("getAndSet", "(Ljava/lang/Object;I)I", iu_getset), M("getAndAdd", "(Ljava/lang/Object;I)I", iu_getadd),
    M("addAndGet", "(Ljava/lang/Object;I)I", iu_addget), M("incrementAndGet", "(Ljava/lang/Object;)I", iu_incget),
    M("getAndIncrement", "(Ljava/lang/Object;)I", iu_getinc),
};
static const jmethod T_RU[] = {
    M("get", "(Ljava/lang/Object;)Ljava/lang/Object;", ru_get),
    M("set", "(Ljava/lang/Object;Ljava/lang/Object;)V", ru_set),
    M("lazySet", "(Ljava/lang/Object;Ljava/lang/Object;)V", ru_set),
    M("compareAndSet", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z", ru_cas),
    M("weakCompareAndSet", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z", ru_cas),
    M("getAndSet", "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", ru_getset),
};
#define CLASS(sym, nm, tbl) \
    const jclass sym = { nm, &CLASS_java_lang_Object, sizeof(UpdaterObj), tbl, \
        (uint32_t)(sizeof(tbl) / sizeof((tbl)[0])), 0, 0, 0, 0, 0, 0 }
CLASS(CLASS_java_util_concurrent_atomic_AtomicLongFieldUpdater, "java/util/concurrent/atomic/AtomicLongFieldUpdater", T_LU);
CLASS(CLASS_java_util_concurrent_atomic_AtomicIntegerFieldUpdater, "java/util/concurrent/atomic/AtomicIntegerFieldUpdater", T_IU);
CLASS(CLASS_java_util_concurrent_atomic_AtomicReferenceFieldUpdater, "java/util/concurrent/atomic/AtomicReferenceFieldUpdater", T_RU);
