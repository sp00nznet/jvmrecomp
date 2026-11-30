/* Jni.c -- the natives of tests/java/Jni.java. Built against the reference
 * JDK's jni.h as a shared library for the reference run, and against
 * jvmrecomp's runtime/include/jni/jni.h, linked into the lifted program. */
#include <jni.h>
#include <stdio.h>
#include <string.h>

JNIEXPORT jint JNICALL Java_Jni_add(JNIEnv *env, jclass c, jint a, jint b) { (void)env; (void)c; return a + b; }
JNIEXPORT jlong JNICALL Java_Jni_mul(JNIEnv *env, jclass c, jlong a, jlong b) { (void)env; (void)c; return a * b; }
JNIEXPORT jdouble JNICALL Java_Jni_half(JNIEnv *env, jclass c, jdouble v) { (void)env; (void)c; return v / 2; }
JNIEXPORT jboolean JNICALL Java_Jni_isPositive(JNIEnv *env, jclass c, jint v) { (void)env; (void)c; return v > 0 ? JNI_TRUE : JNI_FALSE; }

JNIEXPORT jstring JNICALL Java_Jni_greet(JNIEnv *env, jobject self, jstring who) {
    (void)self;
    const char *w = (*env)->GetStringUTFChars(env, who, NULL);
    char buf[200];
    snprintf(buf, sizeof buf, "hello, %s (%d chars)", w, (int)(*env)->GetStringLength(env, who));
    (*env)->ReleaseStringUTFChars(env, who, w);
    return (*env)->NewStringUTF(env, buf);
}
JNIEXPORT jint JNICALL Java_Jni_sumArray(JNIEnv *env, jobject self, jintArray a) {
    (void)self;
    jsize n = (*env)->GetArrayLength(env, a);
    jint *e = (*env)->GetIntArrayElements(env, a, NULL);
    jint s = 0;
    for (jsize i = 0; i < n; i++) s += e[i];
    (*env)->ReleaseIntArrayElements(env, a, e, JNI_ABORT);
    return s;
}
JNIEXPORT void JNICALL Java_Jni_fillArray(JNIEnv *env, jobject self, jbyteArray a, jbyte v) {
    (void)self;
    jbyte buf[4];
    memset(buf, v, sizeof buf);
    (*env)->SetByteArrayRegion(env, a, 0, 4, buf);
}
JNIEXPORT jint JNICALL Java_Jni_bumpCounter(JNIEnv *env, jobject self, jint by) {
    jclass c = (*env)->GetObjectClass(env, self);
    jfieldID f = (*env)->GetFieldID(env, c, "counter", "I");
    jint v = (*env)->GetIntField(env, self, f) + by;
    (*env)->SetIntField(env, self, f, v);
    jfieldID s = (*env)->GetStaticFieldID(env, c, "staticValue", "I");
    (*env)->SetStaticIntField(env, c, s, (*env)->GetStaticIntField(env, c, s) * 3);
    return v;
}
JNIEXPORT jint JNICALL Java_Jni_callBack(JNIEnv *env, jobject self, jint x) {
    jclass c = (*env)->GetObjectClass(env, self);
    jmethodID twice = (*env)->GetMethodID(env, c, "twice", "(I)I");
    jint t = (*env)->CallIntMethod(env, self, twice, x);
    jmethodID tag = (*env)->GetStaticMethodID(env, c, "tag", "(Ljava/lang/String;I)Ljava/lang/String;");
    jstring s = (jstring)(*env)->CallStaticObjectMethod(env, c, tag, (*env)->NewStringUTF(env, "t"), t);
    return (*env)->GetStringLength(env, s) * 1000 + t;
}
JNIEXPORT void JNICALL Java_Jni_fail(JNIEnv *env, jclass c, jstring msg) {
    (void)c;
    jclass ise = (*env)->FindClass(env, "java/lang/IllegalStateException");
    const char *m = (*env)->GetStringUTFChars(env, msg, NULL);
    (*env)->ThrowNew(env, ise, m);
    (*env)->ReleaseStringUTFChars(env, msg, m);
}
JNIEXPORT jstring JNICALL Java_Jni_className(JNIEnv *env, jclass c, jobject o) {
    (void)c;
    jclass oc = (*env)->GetObjectClass(env, o);
    jclass cc = (*env)->FindClass(env, "java/lang/Class");
    jmethodID getName = (*env)->GetMethodID(env, cc, "getName", "()Ljava/lang/String;");
    return (jstring)(*env)->CallObjectMethod(env, oc, getName);
}
JNIEXPORT jintArray JNICALL Java_Jni_makeArray(JNIEnv *env, jclass c, jint n) {
    (void)c;
    jintArray a = (*env)->NewIntArray(env, n);
    jint v[16];
    for (jint i = 0; i < n && i < 16; i++) v[i] = i * 11;
    (*env)->SetIntArrayRegion(env, a, 0, n, v);
    return a;
}

static jint registered(JNIEnv *env, jclass c, jint x) { (void)env; (void)c; return x * x; }

static jint on_load(JavaVM *vm) {
    JNIEnv *env;
    if ((*vm)->GetEnv(vm, (void **)&env, JNI_VERSION_1_8) != JNI_OK) return JNI_ERR;
    jclass c = (*env)->FindClass(env, "Jni");
    JNINativeMethod m[] = { { (char *)"registered", (char *)"(I)I", (void *)&registered } };
    if ((*env)->RegisterNatives(env, c, m, 1) != 0) return JNI_ERR;
    return JNI_VERSION_1_8;
}
/* a shared library's hook (the reference JVM) and a statically linked one's */
JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) { (void)reserved; return on_load(vm); }
JNIEXPORT jint JNICALL JNI_OnLoad_Jni(JavaVM *vm, void *reserved) { (void)reserved; return on_load(vm); }
