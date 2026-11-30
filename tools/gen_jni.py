"""gen_jni.py -- writes runtime/include/jni/jni.h and runtime/src/jni_slots.h
from the JNI function table's slot order (the JNI specification's numbering,
which is the ABI native libraries are compiled against).

    python3 tools/gen_jni.py

Both outputs are generated; edit this file, not them.
"""
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
T = ["Object", "Boolean", "Byte", "Char", "Short", "Int", "Long", "Float", "Double", "Void"]
P = ["Boolean", "Byte", "Char", "Short", "Int", "Long", "Float", "Double"]
CT = {"Object": "jobject", "Boolean": "jboolean", "Byte": "jbyte", "Char": "jchar", "Short": "jshort",
      "Int": "jint", "Long": "jlong", "Float": "jfloat", "Double": "jdouble", "Void": "void"}
AT = {p: "j%sArray" % p.lower() for p in P}

# (name, return type, parameters after JNIEnv*) in slot order
S = [("reserved0", None, None), ("reserved1", None, None), ("reserved2", None, None), ("reserved3", None, None),
     ("GetVersion", "jint", ""),
     ("DefineClass", "jclass", "const char *name, jobject loader, const jbyte *buf, jsize len"),
     ("FindClass", "jclass", "const char *name"),
     ("FromReflectedMethod", "jmethodID", "jobject method"),
     ("FromReflectedField", "jfieldID", "jobject field"),
     ("ToReflectedMethod", "jobject", "jclass cls, jmethodID id, jboolean isStatic"),
     ("GetSuperclass", "jclass", "jclass sub"),
     ("IsAssignableFrom", "jboolean", "jclass sub, jclass sup"),
     ("ToReflectedField", "jobject", "jclass cls, jfieldID id, jboolean isStatic"),
     ("Throw", "jint", "jthrowable obj"),
     ("ThrowNew", "jint", "jclass cls, const char *msg"),
     ("ExceptionOccurred", "jthrowable", ""),
     ("ExceptionDescribe", "void", ""),
     ("ExceptionClear", "void", ""),
     ("FatalError", "void", "const char *msg"),
     ("PushLocalFrame", "jint", "jint capacity"),
     ("PopLocalFrame", "jobject", "jobject result"),
     ("NewGlobalRef", "jobject", "jobject ref"),
     ("DeleteGlobalRef", "void", "jobject ref"),
     ("DeleteLocalRef", "void", "jobject ref"),
     ("IsSameObject", "jboolean", "jobject a, jobject b"),
     ("NewLocalRef", "jobject", "jobject ref"),
     ("EnsureLocalCapacity", "jint", "jint capacity"),
     ("AllocObject", "jobject", "jclass cls"),
     ("NewObject", "jobject", "jclass cls, jmethodID id, ..."),
     ("NewObjectV", "jobject", "jclass cls, jmethodID id, va_list args"),
     ("NewObjectA", "jobject", "jclass cls, jmethodID id, const jvalue *args"),
     ("GetObjectClass", "jclass", "jobject obj"),
     ("IsInstanceOf", "jboolean", "jobject obj, jclass cls"),
     ("GetMethodID", "jmethodID", "jclass cls, const char *name, const char *sig")]
for t in T:
    S += [("Call%sMethod" % t, CT[t], "jobject obj, jmethodID id, ..."),
          ("Call%sMethodV" % t, CT[t], "jobject obj, jmethodID id, va_list args"),
          ("Call%sMethodA" % t, CT[t], "jobject obj, jmethodID id, const jvalue *args")]
for t in T:
    S += [("CallNonvirtual%sMethod" % t, CT[t], "jobject obj, jclass cls, jmethodID id, ..."),
          ("CallNonvirtual%sMethodV" % t, CT[t], "jobject obj, jclass cls, jmethodID id, va_list args"),
          ("CallNonvirtual%sMethodA" % t, CT[t], "jobject obj, jclass cls, jmethodID id, const jvalue *args")]
S.append(("GetFieldID", "jfieldID", "jclass cls, const char *name, const char *sig"))
S += [("Get%sField" % t, CT[t], "jobject obj, jfieldID id") for t in T[:-1]]
S += [("Set%sField" % t, "void", "jobject obj, jfieldID id, %s v" % CT[t]) for t in T[:-1]]
S.append(("GetStaticMethodID", "jmethodID", "jclass cls, const char *name, const char *sig"))
for t in T:
    S += [("CallStatic%sMethod" % t, CT[t], "jclass cls, jmethodID id, ..."),
          ("CallStatic%sMethodV" % t, CT[t], "jclass cls, jmethodID id, va_list args"),
          ("CallStatic%sMethodA" % t, CT[t], "jclass cls, jmethodID id, const jvalue *args")]
S.append(("GetStaticFieldID", "jfieldID", "jclass cls, const char *name, const char *sig"))
S += [("GetStatic%sField" % t, CT[t], "jclass cls, jfieldID id") for t in T[:-1]]
S += [("SetStatic%sField" % t, "void", "jclass cls, jfieldID id, %s v" % CT[t]) for t in T[:-1]]
S += [("NewString", "jstring", "const jchar *chars, jsize len"),
      ("GetStringLength", "jsize", "jstring s"),
      ("GetStringChars", "const jchar *", "jstring s, jboolean *isCopy"),
      ("ReleaseStringChars", "void", "jstring s, const jchar *chars"),
      ("NewStringUTF", "jstring", "const char *utf"),
      ("GetStringUTFLength", "jsize", "jstring s"),
      ("GetStringUTFChars", "const char *", "jstring s, jboolean *isCopy"),
      ("ReleaseStringUTFChars", "void", "jstring s, const char *chars"),
      ("GetArrayLength", "jsize", "jarray a"),
      ("NewObjectArray", "jobjectArray", "jsize len, jclass cls, jobject init"),
      ("GetObjectArrayElement", "jobject", "jobjectArray a, jsize i"),
      ("SetObjectArrayElement", "void", "jobjectArray a, jsize i, jobject v")]
S += [("New%sArray" % p, AT[p], "jsize len") for p in P]
S += [("Get%sArrayElements" % p, CT[p] + " *", "%s a, jboolean *isCopy" % AT[p]) for p in P]
S += [("Release%sArrayElements" % p, "void", "%s a, %s *elems, jint mode" % (AT[p], CT[p])) for p in P]
S += [("Get%sArrayRegion" % p, "void", "%s a, jsize start, jsize len, %s *buf" % (AT[p], CT[p])) for p in P]
S += [("Set%sArrayRegion" % p, "void", "%s a, jsize start, jsize len, const %s *buf" % (AT[p], CT[p])) for p in P]
S += [("RegisterNatives", "jint", "jclass cls, const JNINativeMethod *methods, jint n"),
      ("UnregisterNatives", "jint", "jclass cls"),
      ("MonitorEnter", "jint", "jobject obj"),
      ("MonitorExit", "jint", "jobject obj"),
      ("GetJavaVM", "jint", "JavaVM **vm"),
      ("GetStringRegion", "void", "jstring s, jsize start, jsize len, jchar *buf"),
      ("GetStringUTFRegion", "void", "jstring s, jsize start, jsize len, char *buf"),
      ("GetPrimitiveArrayCritical", "void *", "jarray a, jboolean *isCopy"),
      ("ReleasePrimitiveArrayCritical", "void", "jarray a, void *p, jint mode"),
      ("GetStringCritical", "const jchar *", "jstring s, jboolean *isCopy"),
      ("ReleaseStringCritical", "void", "jstring s, const jchar *p"),
      ("NewWeakGlobalRef", "jweak", "jobject obj"),
      ("DeleteWeakGlobalRef", "void", "jweak ref"),
      ("ExceptionCheck", "jboolean", ""),
      ("NewDirectByteBuffer", "jobject", "void *addr, jlong capacity"),
      ("GetDirectBufferAddress", "void *", "jobject buf"),
      ("GetDirectBufferCapacity", "jlong", "jobject buf"),
      ("GetObjectRefType", "jobjectRefType", "jobject obj"),
      ("GetModule", "jobject", "jclass cls"),
      ("IsVirtualThread", "jboolean", "jobject obj")]

VM = [("reserved0", None, None), ("reserved1", None, None), ("reserved2", None, None),
      ("DestroyJavaVM", "jint", ""),
      ("AttachCurrentThread", "jint", "void **penv, void *args"),
      ("DetachCurrentThread", "jint", ""),
      ("GetEnv", "jint", "void **penv, jint version"),
      ("AttachCurrentThreadAsDaemon", "jint", "void **penv, void *args")]


def header():
    L = ["/* GENERATED by tools/gen_jni.py -- jvmrecomp's JNI interface (MIT).",
         " * The JNI specification's types and function-table slot order, for",
         " * native libraries compiled against jvmrecomp (runtime/src/jni.c). */",
         "#ifndef JVMRECOMP_JNI_H", "#define JVMRECOMP_JNI_H", "#include <stdarg.h>", "#include <stdint.h>", "",
         "#if defined(_WIN32)", "#define JNIEXPORT __declspec(dllexport)", "#define JNICALL __stdcall", "#else",
         "#define JNIEXPORT __attribute__((visibility(\"default\")))", "#define JNICALL", "#endif", "",
         "#define JNI_FALSE 0", "#define JNI_TRUE 1", "#define JNI_OK 0", "#define JNI_ERR (-1)",
         "#define JNI_EDETACHED (-2)", "#define JNI_EVERSION (-3)", "#define JNI_COMMIT 1", "#define JNI_ABORT 2",
         "#define JNI_VERSION_1_1 0x00010001", "#define JNI_VERSION_1_2 0x00010002", "#define JNI_VERSION_1_4 0x00010004",
         "#define JNI_VERSION_1_6 0x00010006", "#define JNI_VERSION_1_8 0x00010008", "#define JNI_VERSION_9 0x00090000",
         "#define JNI_VERSION_10 0x000a0000", "#define JNI_VERSION_19 0x00130000", "#define JNI_VERSION_20 0x00140000",
         "#define JNI_VERSION_21 0x00150000", "",
         "typedef int32_t jint; typedef int64_t jlong; typedef int8_t jbyte;",
         "typedef uint8_t jboolean; typedef uint16_t jchar; typedef int16_t jshort;",
         "typedef float jfloat; typedef double jdouble; typedef jint jsize;", "",
         "#ifdef __cplusplus",
         "class _jobject {}; typedef _jobject *jobject;", "#else",
         "struct _jobject; typedef struct _jobject *jobject;", "#endif",
         "typedef jobject jclass, jthrowable, jstring, jarray, jweak;",
         "typedef jarray jbooleanArray, jbyteArray, jcharArray, jshortArray, jintArray, jlongArray,",
         "    jfloatArray, jdoubleArray, jobjectArray;",
         "typedef union jvalue { jboolean z; jbyte b; jchar c; jshort s; jint i; jlong j; jfloat f; jdouble d; jobject l; } jvalue;",
         "struct _jfieldID; typedef struct _jfieldID *jfieldID;",
         "struct _jmethodID; typedef struct _jmethodID *jmethodID;",
         "typedef enum _jobjectType { JNIInvalidRefType = 0, JNILocalRefType = 1, JNIGlobalRefType = 2,",
         "    JNIWeakGlobalRefType = 3 } jobjectRefType;",
         "typedef struct { char *name; char *signature; void *fnPtr; } JNINativeMethod;", "",
         "struct JNINativeInterface_; struct JNIInvokeInterface_;",
         "typedef const struct JNINativeInterface_ *JNIEnv;",
         "typedef const struct JNIInvokeInterface_ *JavaVM;", "",
         "struct JNINativeInterface_ {"]
    for name, rt, ps in S:
        if rt is None:
            L.append("    void *%s;" % name)
        else:
            L.append("    %s (JNICALL *%s)(JNIEnv *env%s);" % (rt, name, ", " + ps if ps else ""))
    L += ["};", "", "struct JNIInvokeInterface_ {"]
    for name, rt, ps in VM:
        if rt is None:
            L.append("    void *%s;" % name)
        else:
            L.append("    %s (JNICALL *%s)(JavaVM *vm%s);" % (rt, name, ", " + ps if ps else ""))
    L += ["};", "",
          "/* the slot count: jni.c fills every slot; one it doesn't implement aborts with its name */",
          "#define JVMRECOMP_JNI_SLOTS %d" % len(S), "#endif", ""]
    return "\n".join(L)


os.makedirs(os.path.join(ROOT, "runtime/include/jni"), exist_ok=True)
open(os.path.join(ROOT, "runtime/include/jni/jni.h"), "w", newline="\n").write(header())
open(os.path.join(ROOT, "runtime/src/jni_slots.h"), "w", newline="\n").write(
    "/* GENERATED by tools/gen_jni.py -- JNI function-table slot numbers */\n"
    "enum {\n" + "".join("    JS_%s = %d,\n" % (n, i) for i, (n, _r, _p) in enumerate(S)) +
    "    JS_COUNT = %d\n};\n" % len(S) +
    "enum {\n" + "".join("    JV_%s = %d,\n" % (n, i) for i, (n, _r, _p) in enumerate(VM)) + "};\n")
print("JNI slots:", len(S))
