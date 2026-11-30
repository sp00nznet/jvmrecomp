/*
 * reflect2.c -- java.lang.reflect over the lifter's metadata (generated
 * _reflect.c and _fields.c): Class.forName on the closed world, the
 * declared and public methods, fields and constructors, Method.invoke,
 * Constructor.newInstance, Field get/set, Class.newInstance and
 * getEnumConstants.
 *
 * Only lifted classes are visible to forName and have members; a runtime
 * class (String, Integer, ...) is found by name but reports no members.
 * ponytail: no annotations (isAnnotationPresent is false, getAnnotation
 * null), no generic signatures, setAccessible is a no-op (everything is
 * accessible), and a class the program names but never lifted gets a
 * Class with only its name.
 */
#include "jvm/runtime.h"
#include <stdio.h>

extern const jclass PRIM_boolean, PRIM_byte, PRIM_char, PRIM_short, PRIM_int, PRIM_long,
    PRIM_float, PRIM_double, PRIM_void;
extern const jclass CLASS_java_lang_Object, CLASS_java_lang_String, CLASS_java_lang_Class;
const jclass *j_array_class_of(const jclass *elem);

/* ---- exceptions ----------------------------------------------------------------- */
#define EXC(sym, nm, sup) const jclass sym = { nm, sup, (uint32_t)sizeof(ThrowableObj), 0, 0, 0, 0, 0, 0, 0, 0 }
extern const jclass CLASS_java_lang_Exception;
EXC(CLASS_java_lang_ReflectiveOperationException, "java/lang/ReflectiveOperationException", &CLASS_java_lang_Exception);
EXC(CLASS_java_lang_ClassNotFoundException, "java/lang/ClassNotFoundException", &CLASS_java_lang_ReflectiveOperationException);
EXC(CLASS_java_lang_NoSuchMethodException, "java/lang/NoSuchMethodException", &CLASS_java_lang_ReflectiveOperationException);
EXC(CLASS_java_lang_NoSuchFieldException, "java/lang/NoSuchFieldException", &CLASS_java_lang_ReflectiveOperationException);
EXC(CLASS_java_lang_InstantiationException, "java/lang/InstantiationException", &CLASS_java_lang_ReflectiveOperationException);
EXC(CLASS_java_lang_IllegalAccessException, "java/lang/IllegalAccessException", &CLASS_java_lang_ReflectiveOperationException);
EXC(CLASS_java_lang_reflect_InvocationTargetException, "java/lang/reflect/InvocationTargetException", &CLASS_java_lang_ReflectiveOperationException);

static void throw_named(const jclass *c, const char *what, const char *name) {
    char m[300];
    snprintf(m, sizeof m, "%s%s", what, name);
    for (char *p = m; *p; p++) if (*p == '/') *p = '.';
    j_throw_class(c, m);
}

/* ---- the class table ------------------------------------------------------------ */
const jrefl_class *j_refl_find(const char *name) {
    uint32_t lo = 0, hi = j_refl_nclasses;
    while (lo < hi) {
        uint32_t mid = (lo + hi) / 2;
        int c = strcmp(j_refl_classes[mid].name, name);
        if (c == 0) return &j_refl_classes[mid];
        if (c < 0) lo = mid + 1; else hi = mid;
    }
    return NULL;
}
const jrefl_class *j_refl_of(const jclass *cls) {
    if (!cls || !cls->name) return NULL;
    const jrefl_class *r = j_refl_find(cls->name);
    return r && r->cls == cls ? r : NULL;
}

/* runtime classes forName can find (they have no reflective members) */
extern const jclass CLASS_java_lang_Error, CLASS_java_lang_IllegalStateException,
    CLASS_java_lang_UnsupportedOperationException, CLASS_java_lang_OutOfMemoryError,
    CLASS_java_lang_UnsatisfiedLinkError, CLASS_java_lang_NoClassDefFoundError;
extern const jclass CLASS_java_lang_Integer, CLASS_java_lang_Long, CLASS_java_lang_Float,
    CLASS_java_lang_Double, CLASS_java_lang_Boolean, CLASS_java_lang_Character,
    CLASS_java_lang_Short, CLASS_java_lang_Byte, CLASS_java_lang_Thread,
    CLASS_java_lang_StringBuilder, CLASS_java_lang_Enum, CLASS_java_lang_Throwable;
static const jclass *const g_runtime_named[] = {
    &CLASS_java_lang_Object, &CLASS_java_lang_String, &CLASS_java_lang_Class,
    &CLASS_java_lang_Integer, &CLASS_java_lang_Long, &CLASS_java_lang_Float,
    &CLASS_java_lang_Double, &CLASS_java_lang_Boolean, &CLASS_java_lang_Character,
    &CLASS_java_lang_Short, &CLASS_java_lang_Byte, &CLASS_java_lang_Thread,
    &CLASS_java_lang_StringBuilder, &CLASS_java_lang_Enum, &CLASS_java_lang_Throwable,
    &CLASS_java_lang_Exception, &CLASS_java_lang_RuntimeException, &CLASS_java_lang_Error,
    &CLASS_java_lang_IllegalStateException, &CLASS_java_lang_IllegalArgumentException,
    &CLASS_java_lang_NullPointerException, &CLASS_java_lang_UnsupportedOperationException,
    &CLASS_java_lang_OutOfMemoryError, &CLASS_java_lang_UnsatisfiedLinkError, &CLASS_java_io_IOException,
    &CLASS_java_lang_ArrayIndexOutOfBoundsException, &CLASS_java_lang_ClassCastException,
    &CLASS_java_lang_ArithmeticException, &CLASS_java_lang_NoClassDefFoundError,
};

/* a class named in a descriptor that is neither lifted nor the runtime's:
 * a Class with just the name (made once, under the runtime lock) */
struct named { struct named *next; jclass cls; };
static struct named *g_named;
static const jclass *named_class(const char *name, size_t n) {
    j_rt_lock();
    struct named *p = g_named;
    while (p && !(strlen(p->cls.name) == n && memcmp(p->cls.name, name, n) == 0)) p = p->next;
    if (!p) {
        p = (struct named *)calloc(1, sizeof *p);
        char *nm = (char *)malloc(n + 1);
        if (!p || !nm) j_fatal("reflect: out of memory");
        memcpy(nm, name, n); nm[n] = 0;
        p->cls.name = nm;
        p->cls.super = &CLASS_java_lang_Object;
        p->next = g_named; g_named = p;
    }
    j_rt_unlock();
    return &p->cls;
}

/* a class by internal name: lifted, runtime, else name-only */
static const jclass *class_by_name(const char *name, size_t n, int must_exist) {
    char buf[512];
    if (n >= sizeof buf) n = sizeof buf - 1;
    memcpy(buf, name, n); buf[n] = 0;
    const jrefl_class *r = j_refl_find(buf);
    if (r) return r->cls;
    for (size_t i = 0; i < sizeof g_runtime_named / sizeof g_runtime_named[0]; i++)
        if (strcmp(g_runtime_named[i]->name, buf) == 0) return g_runtime_named[i];
    return must_exist ? NULL : named_class(buf, n);
}

/* a lifted or runtime class by internal name, or NULL (JNI FindClass) */
const jclass *j_class_for_name(const char *name) { return class_by_name(name, strlen(name), 1); }

/* the class a field/param descriptor at *d names; advances *d */
static const jclass *class_of_desc(const char **d) {
    const char *p = *d;
    switch (*p) {
        case 'Z': *d = p + 1; return &PRIM_boolean;
        case 'B': *d = p + 1; return &PRIM_byte;
        case 'C': *d = p + 1; return &PRIM_char;
        case 'S': *d = p + 1; return &PRIM_short;
        case 'I': *d = p + 1; return &PRIM_int;
        case 'J': *d = p + 1; return &PRIM_long;
        case 'F': *d = p + 1; return &PRIM_float;
        case 'D': *d = p + 1; return &PRIM_double;
        case 'V': *d = p + 1; return &PRIM_void;
        case 'L': {
            const char *e = strchr(p, ';');
            *d = e + 1;
            return class_by_name(p + 1, (size_t)(e - p - 1), 0);
        }
        case '[': {
            const char *q = p + 1;
            const jclass *el = class_of_desc(&q);
            *d = q;
            switch (p[1]) {
                case 'Z': return &CLASS_array_boolean; case 'B': return &CLASS_array_byte;
                case 'C': return &CLASS_array_char;    case 'S': return &CLASS_array_short;
                case 'I': return &CLASS_array_int;     case 'J': return &CLASS_array_long;
                case 'F': return &CLASS_array_float;   case 'D': return &CLASS_array_double;
                default: return j_array_class_of(el);
            }
        }
    }
    *d = p + 1;
    return &CLASS_java_lang_Object;
}

/* a class as a descriptor ("I", "Ljava/lang/String;", "[I") into out */
static void desc_of_class(const jclass *c, char *out, size_t n) {
    static const struct { const jclass *c; const char *d; } prims[] = {
        { &PRIM_boolean, "Z" }, { &PRIM_byte, "B" }, { &PRIM_char, "C" }, { &PRIM_short, "S" },
        { &PRIM_int, "I" }, { &PRIM_long, "J" }, { &PRIM_float, "F" }, { &PRIM_double, "D" },
        { &PRIM_void, "V" } };
    for (size_t i = 0; i < sizeof prims / sizeof prims[0]; i++)
        if (prims[i].c == c) { snprintf(out, n, "%s", prims[i].d); return; }
    if (c->name[0] == '[') snprintf(out, n, "%s", c->name);
    else snprintf(out, n, "L%s;", c->name);
}

static int desc_nparams(const char *d) {
    int n = 0;
    for (d++; *d != ')'; n++) {
        while (*d == '[') d++;
        d = *d == 'L' ? strchr(d, ';') + 1 : d + 1;
    }
    return n;
}

static void init_class(const jrefl_class *r) { if (r && r->clinit) r->clinit(); }

static const jclass *target(jref cls) { return ((ClassObj *)cls)->target; }

/* ---- Class.forName --------------------------------------------------------------- */
static jref for_name(jref name, int init) {
    if (!name) { j_throw_npe(); return 0; }
    char *n = j_string_to_cstr(name);
    for (char *p = n; *p; p++) if (*p == '.') *p = '/';
    const jclass *c = NULL;
    if (n[0] == '[') { const char *d = n; c = class_of_desc(&d); }
    else c = class_by_name(n, strlen(n), 1);
    if (!c) {
        throw_named(&CLASS_java_lang_ClassNotFoundException, "", n);
        free(n);
        return 0;
    }
    free(n);
    if (init) { init_class(j_refl_of(c)); if (J_EXC) return 0; }
    return j_class_object(c);
}
jref m_java_lang_Class__forName__Ljava_lang_String__Ljava_lang_Class(jref name) { return for_name(name, 1); }
jref m_java_lang_Class__forName__Ljava_lang_StringZLjava_lang_ClassLoader__Ljava_lang_Class(jref name, jint init, jref loader) {
    (void)loader; return for_name(name, init);
}
jref m_java_lang_ClassLoader__loadClass__Ljava_lang_String__Ljava_lang_Class(jref self, jref name) {
    (void)self; return for_name(name, 0);
}

/* ---- Method, Constructor, Field objects ------------------------------------------- */
typedef struct MemberObj {
    jobject hdr;
    const jclass *owner;
    const jrefl_method *m;          /* Method, Constructor */
    const jfield_info *f;           /* Field */
} MemberObj;
extern const jclass CLASS_java_lang_reflect_Method, CLASS_java_lang_reflect_Constructor,
    CLASS_java_lang_reflect_Field;

static jref new_member(const jclass *k, const jclass *owner, const jrefl_method *m, const jfield_info *f) {
    MemberObj *o = (MemberObj *)j_new(k);
    o->owner = owner; o->m = m; o->f = f;
    return (jref)o;
}
#define MEM(o) ((MemberObj *)(o))

static int is_ctor(const jrefl_method *m) { return strcmp(m->name, "<init>") == 0; }

/* the methods (want 0), constructors (1) of r, optionally only public ones */
static jref members(const jclass *c, int ctors, int public_only, int inherited) {
    jint n = 0;
    for (int pass = 0; pass < 2; pass++) {
        jref arr = pass ? j_anewarray(ctors ? &CLASS_java_lang_reflect_Constructor
                                            : &CLASS_java_lang_reflect_Method, n) : 0;
        jint k = 0;
        for (const jclass *x = c; x; x = inherited ? x->super : NULL) {
            const jrefl_class *r = j_refl_of(x);
            for (uint32_t i = 0; r && i < r->nmethods; i++) {
                const jrefl_method *m = &r->methods[i];
                if (is_ctor(m) != ctors || (public_only && !(m->access & 0x0001))) continue;
                if (inherited && x != c) {           /* hidden by an override below */
                    int dup = 0;
                    for (const jclass *y = c; y != x && !dup; y = y->super) {
                        const jrefl_class *ry = j_refl_of(y);
                        for (uint32_t j = 0; ry && j < ry->nmethods && !dup; j++)
                            dup = strcmp(ry->methods[j].name, m->name) == 0 && strcmp(ry->methods[j].desc, m->desc) == 0;
                    }
                    if (dup) continue;
                }
                if (pass) *j_aref(arr, k) = new_member(ctors ? &CLASS_java_lang_reflect_Constructor
                                                             : &CLASS_java_lang_reflect_Method, x, m, NULL);
                k++;
            }
            if (ctors) break;
        }
        if (pass) return arr;
        n = k;
    }
    return 0;
}
jref m_java_lang_Class__getDeclaredMethods____aLjava_lang_reflect_Method(jref t) { return members(target(t), 0, 0, 0); }
jref m_java_lang_Class__getMethods____aLjava_lang_reflect_Method(jref t) { return members(target(t), 0, 1, 1); }
jref m_java_lang_Class__getDeclaredConstructors____aLjava_lang_reflect_Constructor(jref t) { return members(target(t), 1, 0, 0); }
jref m_java_lang_Class__getConstructors____aLjava_lang_reflect_Constructor(jref t) { return members(target(t), 1, 1, 0); }

/* "(" + the descriptors of Class[] types + ")" */
static int params_desc(jref types, char *out, size_t n) {
    size_t at = 0;
    out[at++] = '(';
    jint k = types ? j_arraylength(types) : 0;
    for (jint i = 0; i < k; i++) {
        jref ty = *j_aref(types, i);
        if (!ty) { j_throw_npe(); return 0; }
        char d[300];
        desc_of_class(target(ty), d, sizeof d);
        size_t l = strlen(d);
        if (at + l + 2 >= n) return 0;
        memcpy(out + at, d, l); at += l;
    }
    out[at++] = ')'; out[at] = 0;
    return 1;
}

static jref find_member(jref t, jref name, jref types, int ctor, int public_only, int inherited) {
    char want[1024];
    if (!params_desc(types, want, sizeof want)) { if (!J_EXC) j_throw_class(&CLASS_java_lang_NoSuchMethodException, "descriptor too long"); return 0; }
    char *n = ctor ? NULL : j_string_to_cstr(name);
    size_t wl = strlen(want);
    const jclass *c = target(t);
    for (const jclass *x = c; x; x = inherited ? x->super : NULL) {
        const jrefl_class *r = j_refl_of(x);
        for (uint32_t i = 0; r && i < r->nmethods; i++) {
            const jrefl_method *m = &r->methods[i];
            if (ctor ? !is_ctor(m) : strcmp(m->name, n) != 0) continue;
            if (public_only && !(m->access & 0x0001)) continue;
            if (strncmp(m->desc, want, wl) != 0) continue;
            free(n);
            return new_member(ctor ? &CLASS_java_lang_reflect_Constructor : &CLASS_java_lang_reflect_Method, x, m, NULL);
        }
        if (ctor) break;
    }
    char msg[600];
    snprintf(msg, sizeof msg, "%s.%s%s", c->name, ctor ? "<init>" : n, want);
    free(n);
    throw_named(&CLASS_java_lang_NoSuchMethodException, "", msg);
    return 0;
}
jref m_java_lang_Class__getDeclaredMethod__Ljava_lang_StringaLjava_lang_Class__Ljava_lang_reflect_Method(jref t, jref n, jref ty) {
    if (!n) { j_throw_npe(); return 0; } return find_member(t, n, ty, 0, 0, 0);
}
jref m_java_lang_Class__getMethod__Ljava_lang_StringaLjava_lang_Class__Ljava_lang_reflect_Method(jref t, jref n, jref ty) {
    if (!n) { j_throw_npe(); return 0; } return find_member(t, n, ty, 0, 1, 1);
}
jref m_java_lang_Class__getDeclaredConstructor__aLjava_lang_Class__Ljava_lang_reflect_Constructor(jref t, jref ty) {
    return find_member(t, 0, ty, 1, 0, 0);
}
jref m_java_lang_Class__getConstructor__aLjava_lang_Class__Ljava_lang_reflect_Constructor(jref t, jref ty) {
    return find_member(t, 0, ty, 1, 1, 0);
}

/* fields */
static jref fields(const jclass *c, int public_only, int inherited) {
    jint n = 0;
    for (int pass = 0; pass < 2; pass++) {
        jref arr = pass ? j_anewarray(&CLASS_java_lang_reflect_Field, n) : 0;
        jint k = 0;
        for (const jclass *x = c; x; x = inherited ? x->super : NULL)
            for (const jfield_info *f = j_fields; f->cls; f++) {
                if (f->cls != x || (public_only && !(f->access & 0x0001))) continue;
                if (pass) *j_aref(arr, k) = new_member(&CLASS_java_lang_reflect_Field, x, NULL, f);
                k++;
            }
        if (pass) return arr;
        n = k;
    }
    return 0;
}
jref m_java_lang_Class__getDeclaredFields____aLjava_lang_reflect_Field(jref t) { return fields(target(t), 0, 0); }
jref m_java_lang_Class__getFields____aLjava_lang_reflect_Field(jref t) { return fields(target(t), 1, 1); }
static jref find_field(jref t, jref name, int public_only, int inherited) {
    if (!name) { j_throw_npe(); return 0; }
    char *n = j_string_to_cstr(name);
    for (const jclass *x = target(t); x; x = inherited ? x->super : NULL)
        for (const jfield_info *f = j_fields; f->cls; f++)
            if (f->cls == x && strcmp(f->name, n) == 0 && (!public_only || (f->access & 0x0001))) {
                free(n);
                return new_member(&CLASS_java_lang_reflect_Field, x, NULL, f);
            }
    throw_named(&CLASS_java_lang_NoSuchFieldException, "", n);
    free(n);
    return 0;
}
jref m_java_lang_Class__getDeclaredField__Ljava_lang_String__Ljava_lang_reflect_Field(jref t, jref n) { return find_field(t, n, 0, 0); }
jref m_java_lang_Class__getField__Ljava_lang_String__Ljava_lang_reflect_Field(jref t, jref n) { return find_field(t, n, 1, 1); }

/* ---- invoking ----------------------------------------------------------------------- */
static jref do_invoke(const jclass *owner, const jrefl_method *m, jref recv, jref args) {
    int np = desc_nparams(m->desc);
    if ((args ? j_arraylength(args) : 0) != np) {
        j_throw_class(&CLASS_java_lang_IllegalArgumentException, "wrong number of arguments");
        return 0;
    }
    void *fn = m->fn;
    if (!(m->access & 0x0008) && !is_ctor(m)) {         /* virtual: the receiver's override */
        if (!recv) { j_throw_npe(); return 0; }
        if (!j_is_subclass(recv->cls, owner)) {
            j_throw_class(&CLASS_java_lang_IllegalArgumentException, "object is not an instance of declaring class");
            return 0;
        }
        if (!(m->access & 0x0002)) fn = j_vfind_opt(recv->cls, m->name, m->desc);
    } else if (m->access & 0x0008) {
        init_class(j_refl_of(owner));
        if (J_EXC) return 0;
    }
    if (!fn) { j_throw_class(&CLASS_java_lang_AbstractMethodError, m->name); return 0; }
    jref r = m->invoke(fn, recv, args ? args : j_anewarray(&CLASS_java_lang_Object, 0));
    if (J_EXC) {                                         /* the method threw: wrap it */
        jref cause = J_EXC;
        J_EXC = NULL;
        ThrowableObj *ite = (ThrowableObj *)j_new(&CLASS_java_lang_reflect_InvocationTargetException);
        ite->cause = cause;
        J_EXC = (jref)ite;
        return 0;
    }
    return r;
}
jref m_java_lang_reflect_Method__invoke__Ljava_lang_ObjectaLjava_lang_Object__Ljava_lang_Object(jref self, jref recv, jref args) {
    return do_invoke(MEM(self)->owner, MEM(self)->m, recv, args);
}
static jref construct(const jclass *c, const jrefl_method *m, jref args) {
    const jrefl_class *r = j_refl_of(c);
    if (!r || (r->access & (0x0200 | 0x0400))) {        /* interface, abstract */
        throw_named(&CLASS_java_lang_InstantiationException, "", c->name);
        return 0;
    }
    init_class(r);
    if (J_EXC) return 0;
    jref o = j_new(c);
    do_invoke(c, m, o, args);
    return J_EXC ? 0 : o;
}
jref m_java_lang_reflect_Constructor__newInstance__aLjava_lang_Object__Ljava_lang_Object(jref self, jref args) {
    return construct(MEM(self)->owner, MEM(self)->m, args);
}
jref m_java_lang_Class__newInstance____Ljava_lang_Object(jref t) {
    const jclass *c = target(t);
    const jrefl_class *r = j_refl_of(c);
    for (uint32_t i = 0; r && i < r->nmethods; i++)
        if (is_ctor(&r->methods[i]) && strcmp(r->methods[i].desc, "()V") == 0)
            return construct(c, &r->methods[i], 0);
    throw_named(&CLASS_java_lang_InstantiationException, "", c->name);
    return 0;
}
/* the enum's constants: its static values() */
jref m_java_lang_Class__getEnumConstants____aLjava_lang_Object(jref t) {
    const jclass *c = target(t);
    const jrefl_class *r = j_refl_of(c);
    if (!r || !(r->access & 0x4000)) return 0;
    for (uint32_t i = 0; i < r->nmethods; i++)
        if (strcmp(r->methods[i].name, "values") == 0 && strncmp(r->methods[i].desc, "()[", 3) == 0)
            return do_invoke(c, &r->methods[i], 0, 0);
    return 0;
}
jint m_java_lang_Class__isEnum____Z(jref t) {
    const jrefl_class *r = j_refl_of(target(t));
    return r && (r->access & 0x4000) && target(t)->super == &CLASS_java_lang_Enum;
}
jint m_java_lang_Class__getModifiers____I(jref t) {
    const jrefl_class *r = j_refl_of(target(t));
    return r ? (jint)(r->access & 0x0E1F) : 0x0001;
}
jint m_java_lang_Class__isPrimitive____Z(jref t) {
    const jclass *c = target(t);
    return c == &PRIM_boolean || c == &PRIM_byte || c == &PRIM_char || c == &PRIM_short ||
           c == &PRIM_int || c == &PRIM_long || c == &PRIM_float || c == &PRIM_double || c == &PRIM_void;
}
jint m_java_lang_Class__isAnnotationPresent__Ljava_lang_Class__Z(jref t, jref a) { (void)t; (void)a; return 0; }
jref m_java_lang_Class__getAnnotation__Ljava_lang_Class__Ljava_lang_annotation_Annotation(jref t, jref a) { (void)t; (void)a; return 0; }

/* ---- Method / Constructor members ---------------------------------------------------- */
static jref m_name(jref s) {
    return is_ctor(MEM(s)->m) ? j_class_name_string(MEM(s)->owner) : j_string_from_utf8(MEM(s)->m->name, -1);
}
static jint m_mods(jref s) { return (jint)(MEM(s)->m->access & 0x0D3F); }
static jref m_class(jref s) { return j_class_object(MEM(s)->owner); }
static jref m_ptypes(jref s) {
    const char *d = MEM(s)->m->desc;
    int n = desc_nparams(d);
    jref a = j_anewarray(&CLASS_java_lang_Class, n);
    d++;
    for (int i = 0; i < n; i++) *j_aref(a, i) = j_class_object(class_of_desc(&d));
    return a;
}
static jint m_pcount(jref s) { return desc_nparams(MEM(s)->m->desc); }
static jref m_rtype(jref s) {
    const char *d = strchr(MEM(s)->m->desc, ')') + 1;
    return j_class_object(class_of_desc(&d));
}
static void m_access(jref s, jint b) { (void)s; (void)b; }
static jint m_false(jref s, jref a) { (void)s; (void)a; return 0; }
static jint m_true(jref s) { (void)s; return 1; }
static jref m_null(jref s, jref a) { (void)s; (void)a; return 0; }
static jref m_tostr(jref s) {
    char b[700];
    snprintf(b, sizeof b, "%s.%s%s", MEM(s)->owner->name, MEM(s)->m->name, MEM(s)->m->desc);
    for (char *p = b; *p && *p != '('; p++) if (*p == '/') *p = '.';
    return j_string_from_utf8(b, -1);
}
static jint m_equals(jref s, jref o) {
    return o && o->cls == s->cls && MEM(o)->m == MEM(s)->m && MEM(o)->f == MEM(s)->f;
}
static jint m_hash(jref s) { return (jint)(((uintptr_t)MEM(s)->m ^ (uintptr_t)MEM(s)->f) >> 3); }

/* ---- Field members ------------------------------------------------------------------- */
static void *field_addr(jref s, jref o) {
    const jfield_info *f = MEM(s)->f;
    if (f->addr) {
        init_class(j_refl_of(MEM(s)->owner));
        return J_EXC ? NULL : f->addr;
    }
    if (!o) { j_throw_npe(); return NULL; }
    if (!j_is_subclass(o->cls, MEM(s)->owner)) {
        j_throw_class(&CLASS_java_lang_IllegalArgumentException, "object is not an instance of the field's class");
        return NULL;
    }
    return (char *)o + f->off;
}
static jref f_get(jref s, jref o) {
    void *p = field_addr(s, o);
    if (!p) return 0;
    switch (MEM(s)->f->desc[0]) {
        case 'Z': return j_box_Z(*(jbyte *)p);   case 'B': return j_box_B(*(jbyte *)p);
        case 'C': return j_box_C(*(jchar *)p);   case 'S': return j_box_S(*(jshort *)p);
        case 'I': return j_box_I(*(jint *)p);    case 'J': return j_box_J(*(jlong *)p);
        case 'F': return j_box_F(*(jfloat *)p);  case 'D': return j_box_D(*(jdouble *)p);
        default:  return *(jref *)p;
    }
}
static void f_set(jref s, jref o, jref v) {
    void *p = field_addr(s, o);
    if (!p) return;
    switch (MEM(s)->f->desc[0]) {
        case 'Z': *(jbyte *)p = (jbyte)j_unbox_Z(v); break;   case 'B': *(jbyte *)p = (jbyte)j_unbox_B(v); break;
        case 'C': *(jchar *)p = (jchar)j_unbox_C(v); break;   case 'S': *(jshort *)p = (jshort)j_unbox_S(v); break;
        case 'I': *(jint *)p = j_unbox_I(v); break;           case 'J': *(jlong *)p = j_unbox_J(v); break;
        case 'F': *(jfloat *)p = j_unbox_F(v); break;         case 'D': *(jdouble *)p = j_unbox_D(v); break;
        default:   /* ponytail: no type check of the stored reference */
            *(jref *)p = v;
    }
}
static jint f_getInt(jref s, jref o) { jref b = f_get(s, o); return J_EXC ? 0 : j_unbox_I(b); }
static jlong f_getLong(jref s, jref o) { jref b = f_get(s, o); return J_EXC ? 0 : j_unbox_J(b); }
static jint f_getBoolean(jref s, jref o) { jref b = f_get(s, o); return J_EXC ? 0 : j_unbox_Z(b); }
static jfloat f_getFloat(jref s, jref o) { jref b = f_get(s, o); return J_EXC ? 0 : j_unbox_F(b); }
static jdouble f_getDouble(jref s, jref o) { jref b = f_get(s, o); return J_EXC ? 0 : j_unbox_D(b); }
static void f_setInt(jref s, jref o, jint v) { f_set(s, o, j_box_I(v)); }
static void f_setLong(jref s, jref o, jlong v) { f_set(s, o, j_box_J(v)); }
static void f_setBoolean(jref s, jref o, jint v) { f_set(s, o, j_box_Z(v)); }
static void f_setFloat(jref s, jref o, jfloat v) { f_set(s, o, j_box_F(v)); }
static void f_setDouble(jref s, jref o, jdouble v) { f_set(s, o, j_box_D(v)); }
static jref f_name(jref s) { return j_string_from_utf8(MEM(s)->f->name, -1); }
static jint f_mods(jref s) { return (jint)(MEM(s)->f->access & 0x00DF); }
static jref f_type(jref s) { const char *d = MEM(s)->f->desc; return j_class_object(class_of_desc(&d)); }
static jref f_tostr(jref s) {
    char b[600];
    snprintf(b, sizeof b, "%s.%s", MEM(s)->owner->name, MEM(s)->f->name);
    for (char *p = b; *p; p++) if (*p == '/') *p = '.';
    return j_string_from_utf8(b, -1);
}

#define M(n, d, f) { n, d, (void *)&f }
#define COMMON \
    M("getModifiers", "()I", m_mods), M("getDeclaringClass", "()Ljava/lang/Class;", m_class), \
    M("getParameterTypes", "()[Ljava/lang/Class;", m_ptypes), M("getParameterCount", "()I", m_pcount), \
    M("setAccessible", "(Z)V", m_access), M("trySetAccessible", "()Z", m_true), \
    M("isAnnotationPresent", "(Ljava/lang/Class;)Z", m_false), \
    M("getAnnotation", "(Ljava/lang/Class;)Ljava/lang/annotation/Annotation;", m_null), \
    M("toString", "()Ljava/lang/String;", m_tostr), M("equals", "(Ljava/lang/Object;)Z", m_equals), \
    M("hashCode", "()I", m_hash), M("getName", "()Ljava/lang/String;", m_name)
static const jmethod T_Method[] = {
    COMMON,
    M("getReturnType", "()Ljava/lang/Class;", m_rtype),
    M("invoke", "(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;",
      m_java_lang_reflect_Method__invoke__Ljava_lang_ObjectaLjava_lang_Object__Ljava_lang_Object),
};
static const jmethod T_Constructor[] = {
    COMMON,
    M("newInstance", "([Ljava/lang/Object;)Ljava/lang/Object;",
      m_java_lang_reflect_Constructor__newInstance__aLjava_lang_Object__Ljava_lang_Object),
};
static const jmethod T_Field[] = {
    M("getName", "()Ljava/lang/String;", f_name), M("getModifiers", "()I", f_mods),
    M("getType", "()Ljava/lang/Class;", f_type), M("getDeclaringClass", "()Ljava/lang/Class;", m_class),
    M("setAccessible", "(Z)V", m_access), M("trySetAccessible", "()Z", m_true),
    M("isAnnotationPresent", "(Ljava/lang/Class;)Z", m_false),
    M("getAnnotation", "(Ljava/lang/Class;)Ljava/lang/annotation/Annotation;", m_null),
    M("toString", "()Ljava/lang/String;", f_tostr), M("equals", "(Ljava/lang/Object;)Z", m_equals),
    M("hashCode", "()I", m_hash),
    M("get", "(Ljava/lang/Object;)Ljava/lang/Object;", f_get),
    M("set", "(Ljava/lang/Object;Ljava/lang/Object;)V", f_set),
    M("getInt", "(Ljava/lang/Object;)I", f_getInt), M("setInt", "(Ljava/lang/Object;I)V", f_setInt),
    M("getLong", "(Ljava/lang/Object;)J", f_getLong), M("setLong", "(Ljava/lang/Object;J)V", f_setLong),
    M("getBoolean", "(Ljava/lang/Object;)Z", f_getBoolean), M("setBoolean", "(Ljava/lang/Object;Z)V", f_setBoolean),
    M("getFloat", "(Ljava/lang/Object;)F", f_getFloat), M("setFloat", "(Ljava/lang/Object;F)V", f_setFloat),
    M("getDouble", "(Ljava/lang/Object;)D", f_getDouble), M("setDouble", "(Ljava/lang/Object;D)V", f_setDouble),
};
#define RCLASS(sym, nm, tbl) \
    const jclass sym = { nm, &CLASS_java_lang_Object, sizeof(MemberObj), tbl, \
        (uint32_t)(sizeof(tbl) / sizeof((tbl)[0])), 0, 0, 0, 0, 0, 0 }
RCLASS(CLASS_java_lang_reflect_Method, "java/lang/reflect/Method", T_Method);
RCLASS(CLASS_java_lang_reflect_Constructor, "java/lang/reflect/Constructor", T_Constructor);
RCLASS(CLASS_java_lang_reflect_Field, "java/lang/reflect/Field", T_Field);

/* java.lang.reflect.Array: jlang3.c */

/* ---- java.lang.Package: a name (ponytail: no manifest attributes) -------------------- */
typedef struct PackageObj { jobject hdr; jref name; } PackageObj;
extern const jclass CLASS_java_lang_Package;
static jref package_name(const jclass *c) {
    const char *n = c && c->name ? c->name : "";
    const char *slash = strrchr(n, '/');
    char b[512];
    size_t l = slash ? (size_t)(slash - n) : 0;
    if (l >= sizeof b) l = sizeof b - 1;
    memcpy(b, n, l); b[l] = 0;
    for (char *p = b; *p; p++) if (*p == '/') *p = '.';
    return j_string_from_utf8(b, -1);
}
jref m_java_lang_Class__getPackageName____Ljava_lang_String(jref t) { return package_name(target(t)); }
jref m_java_lang_Class__getPackage____Ljava_lang_Package(jref t) {
    if (target(t)->name && target(t)->name[0] == '[') return 0;
    PackageObj *p = (PackageObj *)j_new(&CLASS_java_lang_Package);
    p->name = package_name(target(t));
    return (jref)p;
}
static jref pkg_name(jref s) { return ((PackageObj *)s)->name; }
static jref pkg_null(jref s) { (void)s; return 0; }
static jref pkg_tostr(jref s) {
    jref sb = j_cat_begin();
    j_cat_utf8(sb, "package "); j_cat_str(sb, ((PackageObj *)s)->name);
    return j_cat_end(sb);
}
static const jmethod T_Package[] = {
    M("getName", "()Ljava/lang/String;", pkg_name),
    M("getImplementationVersion", "()Ljava/lang/String;", pkg_null),
    M("getImplementationTitle", "()Ljava/lang/String;", pkg_null),
    M("getImplementationVendor", "()Ljava/lang/String;", pkg_null),
    M("getSpecificationVersion", "()Ljava/lang/String;", pkg_null),
    M("getSpecificationTitle", "()Ljava/lang/String;", pkg_null),
    M("toString", "()Ljava/lang/String;", pkg_tostr),
};
RCLASS(CLASS_java_lang_Package, "java/lang/Package", T_Package);

/* ---- java.lang.ClassLoader: one loader for the closed world ----------------------------- */
extern const jclass CLASS_java_lang_ClassLoader;
static jobject g_loader;            /* in data */
static jref loader(void) { g_loader.cls = &CLASS_java_lang_ClassLoader; return &g_loader; }
jref m_java_lang_Class__getClassLoader____Ljava_lang_ClassLoader(jref t) { (void)t; return loader(); }
/* the classlib's ProtectionDomain.jvmrecompDefault(): one code source */
jref m_java_lang_Class__getProtectionDomain____Ljava_security_ProtectionDomain(jref t) {
    (void)t;
    const jrefl_class *r = j_refl_find("java/security/ProtectionDomain");
    for (uint32_t i = 0; r && i < r->nmethods; i++)
        if (!strcmp(r->methods[i].name, "jvmrecompDefault")) return do_invoke(r->cls, &r->methods[i], 0, 0);
    return 0;
}
/* no URLs: resources come as streams (getResourceAsStream, j_on_resource) */
jref m_java_lang_Class__getResource__Ljava_lang_String__Ljava_net_URL(jref t, jref n) { (void)t; (void)n; return 0; }
jref m_java_lang_ClassLoader__getSystemClassLoader____Ljava_lang_ClassLoader(void) { return loader(); }
jref m_java_lang_ClassLoader__getPlatformClassLoader____Ljava_lang_ClassLoader(void) { return loader(); }
jref m_java_lang_Thread__getContextClassLoader____Ljava_lang_ClassLoader(jref t) { (void)t; return loader(); }
void m_java_lang_Thread__setContextClassLoader__Ljava_lang_ClassLoader__V(jref t, jref l) { (void)t; (void)l; }
static jref cl_resource_stream(jref self, jref name) {
    (void)self;
    if (!name) { j_throw_npe(); return 0; }
    if (!j_on_resource) return 0;
    char *n = j_string_to_cstr(name);
    jref r = j_on_resource(n);       /* a loader's names are already absolute */
    free(n);
    return r;
}
jref m_java_lang_ClassLoader__getSystemResourceAsStream__Ljava_lang_String__Ljava_io_InputStream(jref name) {
    return cl_resource_stream(0, name);
}
static jref cl_null(jref s, jref n) { (void)s; (void)n; return 0; }
/* getResources: no URLs (ponytail: resources come one at a time, through
 * j_on_resource); an empty Enumeration from the classlib's Collections */
static jref cl_resources(jref s, jref n) {
    (void)s; (void)n;
    const jrefl_class *r = j_refl_find("java/util/Collections");
    for (uint32_t i = 0; r && i < r->nmethods; i++)
        if (!strcmp(r->methods[i].name, "emptyEnumeration")) return do_invoke(r->cls, &r->methods[i], 0, 0);
    j_throw_class(&CLASS_java_lang_UnsupportedOperationException, "ClassLoader.getResources needs the classlib");
    return 0;
}
static jref cl_parent(jref s) { (void)s; return 0; }
static jref cl_name(jref s) { (void)s; return j_strlit("app"); }
static const jmethod T_ClassLoader[] = {
    M("loadClass", "(Ljava/lang/String;)Ljava/lang/Class;", m_java_lang_ClassLoader__loadClass__Ljava_lang_String__Ljava_lang_Class),
    M("getResourceAsStream", "(Ljava/lang/String;)Ljava/io/InputStream;", cl_resource_stream),
    M("getResource", "(Ljava/lang/String;)Ljava/net/URL;", cl_null),
    M("getResources", "(Ljava/lang/String;)Ljava/util/Enumeration;", cl_resources),
    M("getParent", "()Ljava/lang/ClassLoader;", cl_parent),
    M("getName", "()Ljava/lang/String;", cl_name),
};
RCLASS(CLASS_java_lang_ClassLoader, "java/lang/ClassLoader", T_ClassLoader);

/* ---- more of java.lang.Class ---------------------------------------------------- */
static const jclass *target_of(jref c) { return ((ClassObj *)c)->target; }
static jref cast_fail(jref o, const jclass *to) {
    jref m_java_lang_Class__getName____Ljava_lang_String(jref);
    char *a = j_string_to_cstr(j_class_name_string(o->cls)), *b = j_string_to_cstr(j_class_name_string(to));
    char msg[600];
    snprintf(msg, sizeof msg, "Cannot cast %s to %s", a, b);
    free(a); free(b);
    j_throw_class(&CLASS_java_lang_ClassCastException, msg);
    return 0;
}
jref m_java_lang_Class__cast__Ljava_lang_Object__Ljava_lang_Object(jref t, jref o) {
    if (o && !j_instanceof(o, target_of(t))) return cast_fail(o, target_of(t));
    return o;
}
jref m_java_lang_Class__asSubclass__Ljava_lang_Class__Ljava_lang_Class(jref t, jref c) {
    if (!c) { j_throw_npe(); return 0; }
    if (!j_is_subclass(target_of(t), target_of(c))) { j_throw_class(&CLASS_java_lang_ClassCastException, target_of(t)->name); return 0; }
    return t;
}
/* the class whose name is ours up to the last '$' */
jref m_java_lang_Class__getEnclosingClass____Ljava_lang_Class(jref t) {
    const char *n = target_of(t)->name;
    const char *d = n ? strrchr(n, '$') : 0;
    if (!d || n[0] == '[') return 0;
    const jclass *c = class_by_name(n, (size_t)(d - n), 1);
    return c ? j_class_object(c) : 0;
}
jint m_java_lang_Class__isAnonymousClass____Z(jref t) {
    const char *n = target_of(t)->name;
    const char *d = n ? strrchr(n, '$') : 0;
    if (!d || !d[1]) return 0;
    for (const char *p = d + 1; *p; p++) if (*p < '0' || *p > '9') return 0;
    return 1;
}
jint m_java_lang_Class__isSynthetic____Z(jref t) { (void)t; return 0; }
jint m_java_lang_Class__isHidden____Z(jref t) { (void)t; return 0; }
/* ponytail: no generic signatures are kept; the raw superclass stands in */
jref m_java_lang_Class__getGenericSuperclass____Ljava_lang_reflect_Type(jref t) {
    const jclass *c = target_of(t);
    return c && c->super ? j_class_object(c->super) : 0;
}
/* ponytail: annotations aren't kept yet */
jref m_java_lang_Class__getDeclaredAnnotation__Ljava_lang_Class__Ljava_lang_annotation_Annotation(jref t, jref a) { (void)t; (void)a; return 0; }
static jref type_name(const jclass *c, int canonical) {
    if (c->name[0] == '[') {
        int dims = 0;
        while (c->element && c->name[0] == '[') { dims++; c = c->element; }
        jref base = type_name(c, canonical);
        if (!base) return 0;
        jref sb = j_cat_begin();
        j_cat_str(sb, base);
        for (int i = 0; i < dims; i++) j_cat_str(sb, j_strlit("[]"));
        return j_cat_end(sb);
    }
    if (canonical) {
        jref t = j_class_object(c);
        if (m_java_lang_Class__isAnonymousClass____Z(t)) return 0;
        char *s = j_string_to_cstr(j_class_name_string(c));
        for (char *p = s; *p; p++) if (*p == '$') *p = '.';
        jref r = j_string_from_utf8(s, -1);
        free(s);
        return r;
    }
    return j_class_name_string(c);
}
jref m_java_lang_Class__getTypeName____Ljava_lang_String(jref t) { return type_name(target_of(t), 0); }
jref m_java_lang_Class__getCanonicalName____Ljava_lang_String(jref t) { return type_name(target_of(t), 1); }
