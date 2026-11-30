/*
 * fileio.c -- the natives of the classlib's java.io.File, FileOutputStream
 * and RandomAccessFile (classlib/src/java/io): directories, deletes,
 * renames, listings, times, and byte I/O on C stdio handles.
 */
#if !defined(_WIN32) && !defined(_DEFAULT_SOURCE)
#define _DEFAULT_SOURCE
#endif
#include "jvm/runtime.h"
#include <stdio.h>
#include <sys/stat.h>
#ifdef _WIN32
#include <windows.h>
#include <direct.h>
#include <io.h>
#define mkdir_(p) _mkdir(p)
#define rmdir_(p) _rmdir(p)
#else
#include <dirent.h>
#include <unistd.h>
#define mkdir_(p) mkdir(p, 0777)
#define rmdir_(p) rmdir(p)
#endif

static char *cstr(jref s) { return j_string_to_cstr(s); }

jint m_java_io_File__mkdir0__Ljava_lang_String__Z(jref path) {
    char *p = cstr(path); int r = mkdir_(p) == 0; free(p); return r;
}
jint m_java_io_File__delete0__Ljava_lang_String__Z(jref path) {
    char *p = cstr(path);
    struct stat st;
    int r = 0;
    if (stat(p, &st) == 0) r = (st.st_mode & S_IFDIR) ? rmdir_(p) == 0 : remove(p) == 0;
    free(p);
    return r;
}
jint m_java_io_File__rename0__Ljava_lang_StringLjava_lang_String__Z(jref from, jref to) {
    char *a = cstr(from), *b = cstr(to);
#ifdef _WIN32
    int r = MoveFileExA(a, b, MOVEFILE_REPLACE_EXISTING) != 0;
#else
    int r = rename(a, b) == 0;
#endif
    free(a); free(b);
    return r;
}
jlong m_java_io_File__mtime0__Ljava_lang_String__J(jref path) {
    char *p = cstr(path);
    struct stat st;
    int r = stat(p, &st);
    free(p);
    return r == 0 ? (jlong)st.st_mtime * 1000 : 0;
}
/* create a new empty file; 1 created, 0 it existed, -1 error */
jint m_java_io_File__create0__Ljava_lang_String__I(jref path) {
    char *p = cstr(path);
    struct stat st;
    int r;
    if (stat(p, &st) == 0) r = 0;
    else { FILE *f = fopen(p, "wb"); r = f ? 1 : -1; if (f) fclose(f); }
    free(p);
    return r;
}
/* the names in a directory (no . or ..), or null */
jref m_java_io_File__list0__Ljava_lang_String__aLjava_lang_String(jref path) {
    char *p = cstr(path);
    jint n = 0, cap = 64;
    char **names = (char **)malloc(sizeof(char *) * cap);
#ifdef _WIN32
    char pat[4200];
    snprintf(pat, sizeof pat, "%s/*", p);
    WIN32_FIND_DATAA fd;
    HANDLE h = FindFirstFileA(pat, &fd);
    if (h == INVALID_HANDLE_VALUE) { free(p); free(names); return 0; }
    do {
        const char *nm = fd.cFileName;
#else
    DIR *d = opendir(p);
    if (!d) { free(p); free(names); return 0; }
    struct dirent *e;
    while ((e = readdir(d)) != NULL) {
        const char *nm = e->d_name;
#endif
        if (strcmp(nm, ".") == 0 || strcmp(nm, "..") == 0) continue;
        if (n == cap) { cap *= 2; names = (char **)realloc(names, sizeof(char *) * cap); }
        size_t l = strlen(nm) + 1;
        names[n] = (char *)malloc(l);
        memcpy(names[n++], nm, l);
#ifdef _WIN32
    } while (FindNextFileA(h, &fd));
    FindClose(h);
#else
    }
    closedir(d);
#endif
    free(p);
    jref arr = j_anewarray(&CLASS_java_lang_String, n);
    for (jint i = 0; i < n; i++) {
        *j_aref(arr, i) = j_string_from_utf8(names[i], -1);
        free(names[i]);
    }
    free(names);
    return arr;
}
jint m_java_io_File__access0__Ljava_lang_StringI__Z(jref path, jint mode) {   /* 4 read, 2 write */
    char *p = cstr(path);
#ifdef _WIN32
    int r = _access(p, mode & 6) == 0;
#else
    int r = access(p, (mode & 4 ? R_OK : 0) | (mode & 2 ? W_OK : 0)) == 0;
#endif
    free(p);
    return r;
}

/* ---- FileOutputStream / RandomAccessFile: a FILE * as a long handle --------------- */
jlong m_java_io_FileOutputStream__open0__Ljava_lang_StringZ__J(jref name, jint append) {
    char *p = cstr(name);
    FILE *f = fopen(p, append ? "ab" : "wb");
    free(p);
    return (jlong)(intptr_t)f;
}
void m_java_io_FileOutputStream__write0__JI__V(jlong h, jint b) {
    if (h) fputc(b & 0xff, (FILE *)(intptr_t)h);
}
void m_java_io_FileOutputStream__writeBytes0__JaBII__V(jlong h, jref b, jint off, jint len) {
    if (h && len > 0) fwrite((char *)J_ARRDATA(b) + off, 1, (size_t)len, (FILE *)(intptr_t)h);
}
void m_java_io_FileOutputStream__flush0__J__V(jlong h) { if (h) fflush((FILE *)(intptr_t)h); }
void m_java_io_FileOutputStream__close0__J__V(jlong h) { if (h) fclose((FILE *)(intptr_t)h); }

jlong m_java_io_RandomAccessFile__open0__Ljava_lang_StringZ__J(jref name, jint write) {
    char *p = cstr(name);
    FILE *f = fopen(p, write ? "r+b" : "rb");
    if (!f && write) f = fopen(p, "w+b");
    free(p);
    return (jlong)(intptr_t)f;
}
jint m_java_io_RandomAccessFile__read0__J__I(jlong h) { return h ? fgetc((FILE *)(intptr_t)h) : -1; }
jint m_java_io_RandomAccessFile__readBytes0__JaBII__I(jlong h, jref b, jint off, jint len) {
    if (!h) return -1;
    size_t n = fread((char *)J_ARRDATA(b) + off, 1, (size_t)len, (FILE *)(intptr_t)h);
    return n == 0 && len > 0 ? -1 : (jint)n;
}
void m_java_io_RandomAccessFile__writeBytes0__JaBII__V(jlong h, jref b, jint off, jint len) {
    if (h && len > 0) fwrite((char *)J_ARRDATA(b) + off, 1, (size_t)len, (FILE *)(intptr_t)h);
}
void m_java_io_RandomAccessFile__seek0__JJ__V(jlong h, jlong pos) {
#ifdef _WIN32
    if (h) _fseeki64((FILE *)(intptr_t)h, pos, SEEK_SET);
#else
    if (h) fseeko((FILE *)(intptr_t)h, (off_t)pos, SEEK_SET);
#endif
}
jlong m_java_io_RandomAccessFile__tell0__J__J(jlong h) {
#ifdef _WIN32
    return h ? _ftelli64((FILE *)(intptr_t)h) : 0;
#else
    return h ? (jlong)ftello((FILE *)(intptr_t)h) : 0;
#endif
}
jlong m_java_io_RandomAccessFile__length0__J__J(jlong h) {
    if (!h) return 0;
    jlong at = m_java_io_RandomAccessFile__tell0__J__J(h);
    FILE *f = (FILE *)(intptr_t)h;
    fseek(f, 0, SEEK_END);
    jlong n = m_java_io_RandomAccessFile__tell0__J__J(h);
    m_java_io_RandomAccessFile__seek0__JJ__V(h, at);
    return n;
}
void m_java_io_RandomAccessFile__close0__J__V(jlong h) { if (h) fclose((FILE *)(intptr_t)h); }

/* ---- java.security.SecureRandom: a java.util.Random seeded from, and
 * answering generateSeed/nextBytes with, the OS's entropy ------------------------ */
#ifdef _WIN32
#include <bcrypt.h>
#pragma comment(lib, "bcrypt.lib")
static int os_random(void *buf, size_t n) {
    return BCryptGenRandom(NULL, (PUCHAR)buf, (ULONG)n, BCRYPT_USE_SYSTEM_PREFERRED_RNG) == 0;
}
#else
#include <sys/random.h>
static int os_random(void *buf, size_t n) {
    for (size_t at = 0; at < n; ) {
        ssize_t r = getrandom((char *)buf + at, n - at, 0);
        if (r <= 0) return 0;
        at += (size_t)r;
    }
    return 1;
}
#endif
extern const jclass CLASS_java_util_Random, CLASS_java_security_SecureRandom;
void m_java_security_SecureRandom___init_____V(jref t) {
    uint64_t s = 0;
    if (!os_random(&s, sizeof s)) j_fatal("SecureRandom: no OS entropy");
    ((RandomObj *)t)->seed = (s ^ 0x5DEECE66Dull) & ((1ull << 48) - 1);
}
static jref sr_bytes(jint n) {
    if (n < 0) { j_throw_class(&CLASS_java_lang_IllegalArgumentException, "numBytes is negative"); return 0; }
    jref a = j_newarray(J_AT_B, n);
    if (a && n && !os_random(J_ARRDATA(a), (size_t)n)) j_fatal("SecureRandom: no OS entropy");
    return a;
}
jref m_java_security_SecureRandom__generateSeed__I__aB(jref t, jint n) { (void)t; return sr_bytes(n); }
void m_java_security_SecureRandom__nextBytes__aB__V(jref t, jref b) {
    (void)t;
    if (!b) { j_throw_npe(); return; }
    if (!os_random(J_ARRDATA(b), (size_t)j_arraylength(b))) j_fatal("SecureRandom: no OS entropy");
}
#define M(n, d, f) { n, d, (void *)&f }
static const jmethod T_SecureRandom[] = {
    M("generateSeed", "(I)[B", m_java_security_SecureRandom__generateSeed__I__aB),
    M("nextBytes", "([B)V", m_java_security_SecureRandom__nextBytes__aB__V),
};
const jclass CLASS_java_security_SecureRandom = { "java/security/SecureRandom", &CLASS_java_util_Random,
    (uint32_t)sizeof(RandomObj), T_SecureRandom, 2, 0, 0, 0, 0, 0, 0 };
