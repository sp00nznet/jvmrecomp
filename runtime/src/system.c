/*
 * system.c -- java.lang.System's streams, properties and library loading.
 *
 * Properties: System.setProperty stores; getProperty looks there, then asks
 * the host (j_on_property), then answers the standard keys (os.name,
 * user.home, line.separator, java.version, ...).
 * loadLibrary/load: native libraries are linked into the program (jni.c).
 * loadLibrary runs the library's JNI_OnLoad_<name> when it has one; a name
 * with none is logged to stderr ("jvmrecomp: loadLibrary NAME") and still
 * succeeds: its natives bind on first call (Java_* exports) or throw
 * UnsatisfiedLinkError.
 */
#include "jvm/runtime.h"
#include <stdio.h>
#ifdef _WIN32
#include <direct.h>
#define getcwd _getcwd
#else
#include <unistd.h>
#endif

extern jref S_java_lang_System__out__Ljava_io_PrintStream, S_java_lang_System__err__Ljava_io_PrintStream;
extern const jclass CLASS_java_lang_UnsupportedOperationException;

void m_java_lang_System__setOut__Ljava_io_PrintStream__V(jref s) { S_java_lang_System__out__Ljava_io_PrintStream = s; }
void m_java_lang_System__setErr__Ljava_io_PrintStream__V(jref s) { S_java_lang_System__err__Ljava_io_PrintStream = s; }
jref m_java_lang_System__getSecurityManager____Ljava_lang_SecurityManager(void) { return 0; }

/* the program's own properties: key/value String pairs (in data: scanned) */
#define NPROPS 512
static jref g_keys[NPROPS], g_vals[NPROPS];
static int g_nprops;

static int prop_index(jref key) {
    for (int i = 0; i < g_nprops; i++) if (j_equals(g_keys[i], key)) return i;
    return -1;
}

static jref standard(const char *k) {
    char b[4096];
    const char *v = NULL;
#ifdef _WIN32
    if (!strcmp(k, "os.name")) v = "Windows 10";
    else if (!strcmp(k, "line.separator")) v = "\r\n";
    else if (!strcmp(k, "file.separator")) v = "\\";
    else if (!strcmp(k, "path.separator")) v = ";";
    else if (!strcmp(k, "user.home")) v = getenv("USERPROFILE");
    else if (!strcmp(k, "user.name")) v = getenv("USERNAME");
    else if (!strcmp(k, "java.io.tmpdir")) v = getenv("TEMP");
#else
    if (!strcmp(k, "os.name")) v = "Linux";
    else if (!strcmp(k, "line.separator")) v = "\n";
    else if (!strcmp(k, "file.separator")) v = "/";
    else if (!strcmp(k, "path.separator")) v = ":";
    else if (!strcmp(k, "user.home")) v = getenv("HOME");
    else if (!strcmp(k, "user.name")) v = getenv("USER");
    else if (!strcmp(k, "java.io.tmpdir")) v = "/tmp";
#endif
    else if (!strcmp(k, "os.arch")) v = "amd64";
    else if (!strcmp(k, "java.version") || !strcmp(k, "java.specification.version")) v = "25";
    else if (!strcmp(k, "java.vendor")) v = "jvmrecomp";
    else if (!strcmp(k, "java.vm.name")) v = "jvmrecomp";
    else if (!strcmp(k, "file.encoding") || !strcmp(k, "sun.jnu.encoding")) v = "UTF-8";
    /* the locale a stock JVM reports on an English system; Locale.getDefault agrees (locale.c) */
    else if (!strcmp(k, "user.language")) v = "en";
    else if (!strcmp(k, "user.country")) v = "US";
    else if (!strcmp(k, "java.class.version")) v = "69.0";
    else if (!strcmp(k, "java.vm.version") || !strcmp(k, "java.runtime.version")) v = "25";
    else if (!strcmp(k, "java.runtime.name")) v = "jvmrecomp";
    else if (!strcmp(k, "java.class.path")) v = "";
    else if (!strcmp(k, "user.dir")) {
        if (getcwd(b, sizeof b)) v = b;
    }
    return v ? j_string_from_utf8(v, -1) : 0;
}

jref m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(jref key) {
    if (!key) { j_throw_npe(); return 0; }
    j_rt_lock();
    int i = prop_index(key);
    jref r = i >= 0 ? g_vals[i] : 0;
    j_rt_unlock();
    if (i >= 0) return r;
    char *k = j_string_to_cstr(key);
    r = j_on_property ? j_on_property(k) : 0;
    if (!r) r = standard(k);
    free(k);
    return r;
}
jref m_java_lang_System__setProperty__Ljava_lang_StringLjava_lang_String__Ljava_lang_String(jref key, jref val) {
    if (!key || !val) { j_throw_npe(); return 0; }
    jref old = m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(key);
    j_rt_lock();
    int i = prop_index(key);
    if (i < 0 && g_nprops < NPROPS) { i = g_nprops++; g_keys[i] = key; }
    if (i >= 0) g_vals[i] = val;
    j_rt_unlock();
    return old;
}
jref m_java_lang_System__clearProperty__Ljava_lang_String__Ljava_lang_String(jref key) {
    if (!key) { j_throw_npe(); return 0; }
    jref old = m_java_lang_System__getProperty__Ljava_lang_String__Ljava_lang_String(key);
    j_rt_lock();
    int i = prop_index(key);
    if (i >= 0) { g_keys[i] = g_keys[g_nprops - 1]; g_vals[i] = g_vals[g_nprops - 1]; g_nprops--; }
    j_rt_unlock();
    return old;
}

static void log_load(const char *what, jref name) {
    char *n = j_string_to_cstr(name);
    fprintf(stderr, "jvmrecomp: %s %s\n", what, n);
    free(n);
}
int j_jni_load_library(const char *name);
void m_java_lang_System__loadLibrary__Ljava_lang_String__V(jref name) {
    if (!name) { j_throw_npe(); return; }
    char *n = j_string_to_cstr(name);
    int linked = j_jni_load_library(n);    /* runs JNI_OnLoad_<name> if the program has it */
    free(n);
    if (!linked) log_load("loadLibrary", name);
}
/* System.load(path): the library is linked in, so the file only names it:
 * its base name without the extension (and "lib" on Unix). A loader that
 * extracts a library under a decorated name (sqlite-jdbc's
 * "sqlite-<version>-<id>-sqlitejdbc.dll") is matched by the part after the
 * last '-'. */
void m_java_lang_System__load__Ljava_lang_String__V(jref name) {
    if (!name) { j_throw_npe(); return; }
    char *n = j_string_to_cstr(name);
    char *b = n;
    for (char *q = n; *q; q++) if (*q == '/' || *q == '\\') b = q + 1;
    char *dot = strrchr(b, '.');
    if (dot && (!strcmp(dot, ".dll") || !strcmp(dot, ".so") || !strcmp(dot, ".dylib") || !strcmp(dot, ".jnilib"))) *dot = 0;
#ifndef _WIN32
    if (!strncmp(b, "lib", 3)) b += 3;
#endif
    int linked = j_jni_load_library(b);
    if (!linked && strrchr(b, '-')) linked = j_jni_load_library(strrchr(b, '-') + 1);
    free(n);
    if (!linked) log_load("load", name);
}
jref m_java_lang_System__mapLibraryName__Ljava_lang_String__Ljava_lang_String(jref name) {
    if (!name) { j_throw_npe(); return 0; }
    jref sb = j_cat_begin();
#ifdef _WIN32
    j_cat_str(sb, name); j_cat_utf8(sb, ".dll");
#else
    j_cat_utf8(sb, "lib"); j_cat_str(sb, name); j_cat_utf8(sb, ".so");
#endif
    return j_cat_end(sb);
}

/* ---- PrintStream on a file: a FileOutputStream from the classlib, found
 * through the reflection metadata (the runtime links without the classlib) */
static jref open_fos(jref file_or_name, const char *ctor_desc) {
    const jrefl_class *r = j_refl_find("java/io/FileOutputStream");
    for (uint32_t i = 0; r && i < r->nmethods; i++)
        if (!strcmp(r->methods[i].name, "<init>") && !strcmp(r->methods[i].desc, ctor_desc)) {
            if (r->clinit) r->clinit();
            jref o = j_new(r->cls);
            ((void (*)(jref, jref))r->methods[i].fn)(o, file_or_name);
            return J_EXC ? 0 : o;
        }
    j_throw_class(&CLASS_java_lang_UnsupportedOperationException, "PrintStream on a file needs the classlib's FileOutputStream");
    return 0;
}
void m_java_io_PrintStream___init___Ljava_io_File__V(jref t, jref f) {
    jref o = open_fos(f, "(Ljava/io/File;)V");
    if (o) ((PrintStreamObj *)t)->out = o;
}
void m_java_io_PrintStream___init___Ljava_lang_String__V(jref t, jref name) {
    jref o = open_fos(name, "(Ljava/lang/String;)V");
    if (o) ((PrintStreamObj *)t)->out = o;
}
void m_java_io_PrintStream___init___Ljava_io_FileLjava_lang_String__V(jref t, jref f, jref csn) {
    (void)csn; m_java_io_PrintStream___init___Ljava_io_File__V(t, f);
}
void m_java_io_PrintStream___init___Ljava_io_OutputStreamZLjava_lang_String__V(jref t, jref out, jint af, jref enc) {
    (void)af; (void)enc; ((PrintStreamObj *)t)->out = out;
}
void m_java_io_PrintStream___init___Ljava_io_OutputStreamZLjava_nio_charset_Charset__V(jref t, jref out, jint af, jref cs) {
    (void)af; (void)cs; ((PrintStreamObj *)t)->out = out;
}
