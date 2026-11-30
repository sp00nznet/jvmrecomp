/*
 * class_meta.c -- jclass metadata and method tables for the runtime's own
 * classes (java.lang, java.io.PrintStream, java.util.Vector/Random) and the
 * array classes. Tables list the methods reached by invokevirtual /
 * invokeinterface (j_vfind); static and <init> calls bind directly.
 *
 * Exception classes carry the real super chain so catch dispatch (which
 * tests j_instanceof against the catch type) matches Java.
 *
 * The lifter reads this file (and a profile's runtime sources) to learn
 * which classes and methods the runtime defines: keep one CLASS/CLASS0/
 * IFACE/ARRCLASS per class.
 */
#include "jvm/runtime.h"

/* Functions in jlang.c / strings.c; the tables only take their addresses. */
#define D(f) extern void f(void);
D(m_java_lang_Object__getClass____Ljava_lang_Class)
D(m_java_lang_Object__equals__Ljava_lang_Object__Z)
D(m_java_lang_Object__hashCode____I)
D(m_java_lang_Object__toString____Ljava_lang_String)
D(m_java_lang_Object__clone____Ljava_lang_Object)
D(m_java_lang_Object__wait____V)
D(m_java_lang_Object__wait__J__V)
D(m_java_lang_Object__notify____V)
D(m_java_lang_Object__notifyAll____V)
D(m_java_lang_Class__getName____Ljava_lang_String)
D(m_java_lang_Class__getSimpleName____Ljava_lang_String)
D(m_java_lang_Class__isInstance__Ljava_lang_Object__Z)
D(m_java_lang_Class__desiredAssertionStatus____Z)
D(m_java_lang_Class__toString____Ljava_lang_String)
D(m_java_lang_Class__getResourceAsStream__Ljava_lang_String__Ljava_io_InputStream)
D(m_java_lang_String__charAt__I__C)
D(m_java_lang_String__length____I)
D(m_java_lang_String__isEmpty____Z)
D(m_java_lang_String__hashCode____I)
D(m_java_lang_String__equals__Ljava_lang_Object__Z)
D(m_java_lang_String__compareTo__Ljava_lang_String__I)
D(m_java_lang_String__indexOf__I__I)
D(m_java_lang_String__indexOf__II__I)
D(m_java_lang_String__lastIndexOf__I__I)
D(m_java_lang_String__startsWith__Ljava_lang_String__Z)
D(m_java_lang_String__substring__I__Ljava_lang_String)
D(m_java_lang_String__substring__II__Ljava_lang_String)
D(m_java_lang_String__concat__Ljava_lang_String__Ljava_lang_String)
D(m_java_lang_String__replace__CC__Ljava_lang_String)
D(m_java_lang_String__toLowerCase____Ljava_lang_String)
D(m_java_lang_String__toUpperCase____Ljava_lang_String)
D(m_java_lang_String__trim____Ljava_lang_String)
D(m_java_lang_String__toString____Ljava_lang_String)
D(m_java_lang_Number__intValue____I)
D(m_java_lang_Number__longValue____J)
D(m_java_lang_Number__floatValue____F)
D(m_java_lang_Number__doubleValue____D)
D(m_java_lang_Number__hashCode____I)
D(m_java_lang_Number__equals__Ljava_lang_Object__Z)
D(m_java_lang_Number__toString____Ljava_lang_String)
D(m_java_lang_Short__shortValue____S)
D(m_java_lang_Byte__byteValue____B)
D(m_java_lang_Boolean__booleanValue____Z)
D(m_java_lang_Character__charValue____C)
D(m_java_lang_Runtime__freeMemory____J)
D(m_java_lang_Runtime__totalMemory____J)
D(m_java_lang_Runtime__addShutdownHook__Ljava_lang_Thread__V)
D(m_java_lang_Runtime__removeShutdownHook__Ljava_lang_Thread__Z)
D(m_java_lang_Runtime__availableProcessors____I)
D(m_java_lang_Runtime__maxMemory____J)
D(m_java_lang_Runtime__gc____V)
D(m_java_lang_Runtime__exit__I__V)
D(m_java_lang_Runtime__halt__I__V)
D(m_java_lang_Thread__start____V)
D(m_java_lang_Thread__run____V)
D(m_java_lang_Thread__setPriority__I__V)
D(m_java_lang_Thread__join____V)
D(m_java_lang_Thread__join__J__V)
D(m_java_lang_Thread__getPriority____I)
D(m_java_lang_Thread__setUncaughtExceptionHandler__Ljava_lang_Thread_UncaughtExceptionHandler__V)
D(m_java_lang_Thread__getUncaughtExceptionHandler____Ljava_lang_Thread_UncaughtExceptionHandler)
D(m_java_lang_Object__wait__JI__V)
D(m_java_util_Random__nextInt____I)
D(m_java_util_Vector__addElement__Ljava_lang_Object__V)
D(m_java_util_Vector__elementAt__I__Ljava_lang_Object)
D(m_java_util_Vector__size____I)
D(m_java_lang_Throwable__toString____Ljava_lang_String)
D(m_java_lang_Throwable__getMessage____Ljava_lang_String)
D(m_java_lang_Throwable__getLocalizedMessage____Ljava_lang_String)
D(m_java_lang_Throwable__getCause____Ljava_lang_Throwable)
D(m_java_lang_Throwable__initCause__Ljava_lang_Throwable__Ljava_lang_Throwable)
D(m_java_lang_Throwable__fillInStackTrace____Ljava_lang_Throwable)
D(m_java_lang_Throwable__addSuppressed__Ljava_lang_Throwable__V)
D(m_java_lang_Throwable__printStackTrace____V)
D(m_java_lang_Enum__name____Ljava_lang_String)
D(m_java_lang_Enum__toString____Ljava_lang_String)
D(m_java_lang_Enum__ordinal____I)
D(m_java_lang_Enum__compareTo__Ljava_lang_Enum__I)
D(m_java_io_PrintStream__println__Ljava_lang_String__V)
D(m_java_io_PrintStream__print__Ljava_lang_String__V)
D(m_java_io_PrintStream__println__Ljava_lang_Object__V)
D(m_java_io_PrintStream__print__Ljava_lang_Object__V)
D(m_java_io_PrintStream__println____V)
D(m_java_io_PrintStream__println__I__V)
D(m_java_io_PrintStream__print__I__V)
D(m_java_io_PrintStream__println__J__V)
D(m_java_io_PrintStream__print__J__V)
D(m_java_io_PrintStream__println__Z__V)
D(m_java_io_PrintStream__print__Z__V)
D(m_java_io_PrintStream__println__C__V)
D(m_java_io_PrintStream__print__C__V)
D(m_java_io_PrintStream__println__F__V)
D(m_java_io_PrintStream__print__F__V)
D(m_java_io_PrintStream__println__D__V)
D(m_java_io_PrintStream__print__D__V)
D(m_java_io_PrintStream__flush____V)
D(m_java_lang_String__indexOf__Ljava_lang_String__I)
D(m_java_lang_String__indexOf__Ljava_lang_StringI__I)
D(m_java_lang_String__lastIndexOf__Ljava_lang_String__I)
D(m_java_lang_String__lastIndexOf__II__I)
D(m_java_lang_String__contains__Ljava_lang_CharSequence__Z)
D(m_java_lang_String__endsWith__Ljava_lang_String__Z)
D(m_java_lang_String__startsWith__Ljava_lang_StringI__Z)
D(m_java_lang_String__equalsIgnoreCase__Ljava_lang_String__Z)
D(m_java_lang_String__compareToIgnoreCase__Ljava_lang_String__I)
D(m_java_lang_String__compareTo__Ljava_lang_Object__I)
D(m_java_lang_String__replace__Ljava_lang_CharSequenceLjava_lang_CharSequence__Ljava_lang_String)
D(m_java_lang_String__split__Ljava_lang_String__aLjava_lang_String)
D(m_java_lang_String__split__Ljava_lang_StringI__aLjava_lang_String)
D(m_java_lang_String__replaceAll__Ljava_lang_StringLjava_lang_String__Ljava_lang_String)
D(m_java_lang_String__toCharArray____aC)
D(m_java_lang_Class__cast__Ljava_lang_Object__Ljava_lang_Object)
D(m_java_lang_Class__asSubclass__Ljava_lang_Class__Ljava_lang_Class)
D(m_java_lang_Class__getEnclosingClass____Ljava_lang_Class)
D(m_java_lang_Class__isAnonymousClass____Z)
D(m_java_lang_Class__isSynthetic____Z)
D(m_java_lang_Class__isHidden____Z)
D(m_java_lang_Class__getGenericSuperclass____Ljava_lang_reflect_Type)
D(m_java_lang_Class__getDeclaredAnnotation__Ljava_lang_Class__Ljava_lang_annotation_Annotation)
D(m_java_lang_Class__getTypeName____Ljava_lang_String)
D(m_java_lang_Class__getCanonicalName____Ljava_lang_String)
D(m_java_lang_String__contentEquals__Ljava_lang_CharSequence__Z)
D(m_java_lang_String__regionMatches__ZILjava_lang_StringII__Z)
D(m_java_lang_String__regionMatches__ILjava_lang_StringII__Z)
D(m_java_lang_String__stripLeading____Ljava_lang_String)
D(m_java_lang_String__getChars__IIaCI__V)
D(m_java_lang_String__getBytes____aB)
D(m_java_lang_String__getBytes__Ljava_nio_charset_Charset__aB)
D(m_java_lang_String__getBytes__Ljava_lang_String__aB)
D(m_java_lang_String__intern____Ljava_lang_String)
D(m_java_lang_String__stripTrailing____Ljava_lang_String)
D(m_java_lang_String__strip____Ljava_lang_String)
D(m_java_lang_String__isBlank____Z)
D(m_java_lang_String__codePointAt__I__I)
D(m_java_lang_String__subSequence__II__Ljava_lang_CharSequence)
D(m_java_lang_String__repeat__I__Ljava_lang_String)
D(m_java_lang_String__formatted__aLjava_lang_Object__Ljava_lang_String)
D(m_java_lang_Double__isNaN____Z)
D(m_java_lang_Double__isInfinite____Z)
D(m_java_lang_Double__compareTo__Ljava_lang_Double__I)
D(m_java_lang_String__replaceFirst__Ljava_lang_StringLjava_lang_String__Ljava_lang_String)
D(m_java_lang_String__matches__Ljava_lang_String__Z)
D(m_java_lang_Throwable__getStackTrace____aLjava_lang_StackTraceElement)
D(m_java_lang_Throwable__getSuppressed____aLjava_lang_Throwable)
D(m_java_lang_Throwable__setStackTrace__aLjava_lang_StackTraceElement__V)
D(m_java_lang_Throwable__printStackTrace__Ljava_io_PrintStream__V)
D(m_java_lang_Throwable__printStackTrace__Ljava_io_PrintWriter__V)
D(m_java_lang_Thread__getName____Ljava_lang_String)
D(m_java_lang_Thread__getStackTrace____aLjava_lang_StackTraceElement)
D(m_java_lang_Thread__isInterrupted____Z)
D(m_java_lang_Thread__interrupt____V)
D(m_java_lang_Thread__isDaemon____Z)
D(m_java_lang_Thread__setDaemon__Z__V)
D(m_java_lang_Thread__setName__Ljava_lang_String__V)
D(m_java_lang_Thread__isAlive____Z)
D(m_java_lang_Thread__getId____J)
D(m_java_lang_Thread__threadId____J)
D(m_java_lang_Class__getSuperclass____Ljava_lang_Class)
D(m_java_lang_Class__getInterfaces____aLjava_lang_Class)
D(m_java_lang_Class__getComponentType____Ljava_lang_Class)
D(m_java_lang_Class__isArray____Z)
D(m_java_lang_Class__isInterface____Z)
D(m_java_lang_Class__isAssignableFrom__Ljava_lang_Class__Z)
D(m_java_lang_Class__hashCode____I)
D(m_java_util_Random__nextInt__I__I)
D(m_java_util_Random__nextLong____J)
D(m_java_util_Random__nextDouble____D)
D(m_java_util_Random__nextFloat____F)
D(m_java_util_Random__nextBoolean____Z)
D(m_java_util_Random__setSeed__J__V)
D(m_java_util_Vector__setElementAt__Ljava_lang_ObjectI__V)
D(m_java_lang_String__toLowerCase__Ljava_util_Locale__Ljava_lang_String)
D(m_java_lang_String__toUpperCase__Ljava_util_Locale__Ljava_lang_String)
D(m_java_io_PrintStream__write__I__V)
D(m_java_io_PrintStream__write__aBII__V)
D(m_java_io_PrintStream__close____V)
D(m_java_lang_Class__getDeclaredMethods____aLjava_lang_reflect_Method)
D(m_java_lang_Class__getMethods____aLjava_lang_reflect_Method)
D(m_java_lang_Class__getDeclaredConstructors____aLjava_lang_reflect_Constructor)
D(m_java_lang_Class__getConstructors____aLjava_lang_reflect_Constructor)
D(m_java_lang_Class__getDeclaredMethod__Ljava_lang_StringaLjava_lang_Class__Ljava_lang_reflect_Method)
D(m_java_lang_Class__getMethod__Ljava_lang_StringaLjava_lang_Class__Ljava_lang_reflect_Method)
D(m_java_lang_Class__getDeclaredConstructor__aLjava_lang_Class__Ljava_lang_reflect_Constructor)
D(m_java_lang_Class__getConstructor__aLjava_lang_Class__Ljava_lang_reflect_Constructor)
D(m_java_lang_Class__getDeclaredFields____aLjava_lang_reflect_Field)
D(m_java_lang_Class__getFields____aLjava_lang_reflect_Field)
D(m_java_lang_Class__getDeclaredField__Ljava_lang_String__Ljava_lang_reflect_Field)
D(m_java_lang_Class__getField__Ljava_lang_String__Ljava_lang_reflect_Field)
D(m_java_lang_Class__newInstance____Ljava_lang_Object)
D(m_java_lang_Class__getEnumConstants____aLjava_lang_Object)
D(m_java_lang_Class__isEnum____Z)
D(m_java_lang_Class__getModifiers____I)
D(m_java_lang_Class__isPrimitive____Z)
D(m_java_lang_Class__isAnnotationPresent__Ljava_lang_Class__Z)
D(m_java_lang_Class__getAnnotation__Ljava_lang_Class__Ljava_lang_annotation_Annotation)
D(j_box_compare)
D(m_java_lang_Class__getPackage____Ljava_lang_Package)
D(m_java_lang_Class__getPackageName____Ljava_lang_String)
D(m_java_lang_Runtime__exec__Ljava_lang_String__Ljava_lang_Process)
D(m_java_lang_Runtime__exec__aLjava_lang_String__Ljava_lang_Process)
D(m_java_lang_Class__getClassLoader____Ljava_lang_ClassLoader)
D(m_java_lang_Thread__getContextClassLoader____Ljava_lang_ClassLoader)
D(m_java_lang_Thread__setContextClassLoader__Ljava_lang_ClassLoader__V)
D(m_java_lang_Class__getResource__Ljava_lang_String__Ljava_net_URL)
D(m_java_lang_Enum__getDeclaringClass____Ljava_lang_Class)
D(m_java_lang_Class__getProtectionDomain____Ljava_security_ProtectionDomain)
#undef D

#define M(n, d, f) { n, d, (void *)&f }
#define CLASS(sym, nm, sup, sz, tbl) \
    const jclass sym = { nm, sup, (uint32_t)(sz), tbl, \
        (uint32_t)(sizeof(tbl) / sizeof((tbl)[0])), 0, 0, 0, 0, 0, 0 }
#define CLASS0(sym, nm, sup, sz) \
    const jclass sym = { nm, sup, (uint32_t)(sz), 0, 0, 0, 0, 0, 0, 0, 0 }
#define IFACE(sym, nm) \
    const jclass sym = { nm, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 }

/* ===== java.lang.Object ==================================================== */
static const jmethod T_Object[] = {
    M("getClass", "()Ljava/lang/Class;", m_java_lang_Object__getClass____Ljava_lang_Class),
    M("equals", "(Ljava/lang/Object;)Z", m_java_lang_Object__equals__Ljava_lang_Object__Z),
    M("hashCode", "()I", m_java_lang_Object__hashCode____I),
    M("toString", "()Ljava/lang/String;", m_java_lang_Object__toString____Ljava_lang_String),
    M("clone", "()Ljava/lang/Object;", m_java_lang_Object__clone____Ljava_lang_Object),
    M("wait", "()V", m_java_lang_Object__wait____V),
    M("wait", "(J)V", m_java_lang_Object__wait__J__V),
    M("wait", "(JI)V", m_java_lang_Object__wait__JI__V),
    M("notify", "()V", m_java_lang_Object__notify____V),
    M("notifyAll", "()V", m_java_lang_Object__notifyAll____V),
};
CLASS(CLASS_java_lang_Object, "java/lang/Object", 0, sizeof(jobject), T_Object);

/* ===== interfaces the runtime knows ========================================= */
IFACE(CLASS_java_lang_Runnable, "java/lang/Runnable");
IFACE(CLASS_java_lang_Comparable, "java/lang/Comparable");
IFACE(CLASS_java_lang_CharSequence, "java/lang/CharSequence");
IFACE(CLASS_java_lang_Cloneable, "java/lang/Cloneable");
IFACE(CLASS_java_lang_AutoCloseable, "java/lang/AutoCloseable");
IFACE(CLASS_java_io_Serializable, "java/io/Serializable");

/* ===== java.lang.Class ===================================================== */
static const jmethod T_Class[] = {
    M("cast", "(Ljava/lang/Object;)Ljava/lang/Object;", m_java_lang_Class__cast__Ljava_lang_Object__Ljava_lang_Object),
    M("asSubclass", "(Ljava/lang/Class;)Ljava/lang/Class;", m_java_lang_Class__asSubclass__Ljava_lang_Class__Ljava_lang_Class),
    M("getEnclosingClass", "()Ljava/lang/Class;", m_java_lang_Class__getEnclosingClass____Ljava_lang_Class),
    M("isAnonymousClass", "()Z", m_java_lang_Class__isAnonymousClass____Z),
    M("isSynthetic", "()Z", m_java_lang_Class__isSynthetic____Z),
    M("isHidden", "()Z", m_java_lang_Class__isHidden____Z),
    M("getGenericSuperclass", "()Ljava/lang/reflect/Type;", m_java_lang_Class__getGenericSuperclass____Ljava_lang_reflect_Type),
    M("getDeclaredAnnotation", "(Ljava/lang/Class;)Ljava/lang/annotation/Annotation;", m_java_lang_Class__getDeclaredAnnotation__Ljava_lang_Class__Ljava_lang_annotation_Annotation),
    M("getTypeName", "()Ljava/lang/String;", m_java_lang_Class__getTypeName____Ljava_lang_String),
    M("getCanonicalName", "()Ljava/lang/String;", m_java_lang_Class__getCanonicalName____Ljava_lang_String),
    M("getSuperclass", "()Ljava/lang/Class;", m_java_lang_Class__getSuperclass____Ljava_lang_Class),
    M("getClassLoader", "()Ljava/lang/ClassLoader;", m_java_lang_Class__getClassLoader____Ljava_lang_ClassLoader),
    M("getProtectionDomain", "()Ljava/security/ProtectionDomain;", m_java_lang_Class__getProtectionDomain____Ljava_security_ProtectionDomain),
    M("getResource", "(Ljava/lang/String;)Ljava/net/URL;", m_java_lang_Class__getResource__Ljava_lang_String__Ljava_net_URL),
    M("getPackage", "()Ljava/lang/Package;", m_java_lang_Class__getPackage____Ljava_lang_Package),
    M("getPackageName", "()Ljava/lang/String;", m_java_lang_Class__getPackageName____Ljava_lang_String),
    M("getDeclaredMethods", "()[Ljava/lang/reflect/Method;", m_java_lang_Class__getDeclaredMethods____aLjava_lang_reflect_Method),
    M("getMethods", "()[Ljava/lang/reflect/Method;", m_java_lang_Class__getMethods____aLjava_lang_reflect_Method),
    M("getDeclaredConstructors", "()[Ljava/lang/reflect/Constructor;", m_java_lang_Class__getDeclaredConstructors____aLjava_lang_reflect_Constructor),
    M("getConstructors", "()[Ljava/lang/reflect/Constructor;", m_java_lang_Class__getConstructors____aLjava_lang_reflect_Constructor),
    M("getDeclaredMethod", "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;", m_java_lang_Class__getDeclaredMethod__Ljava_lang_StringaLjava_lang_Class__Ljava_lang_reflect_Method),
    M("getMethod", "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;", m_java_lang_Class__getMethod__Ljava_lang_StringaLjava_lang_Class__Ljava_lang_reflect_Method),
    M("getDeclaredConstructor", "([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;", m_java_lang_Class__getDeclaredConstructor__aLjava_lang_Class__Ljava_lang_reflect_Constructor),
    M("getConstructor", "([Ljava/lang/Class;)Ljava/lang/reflect/Constructor;", m_java_lang_Class__getConstructor__aLjava_lang_Class__Ljava_lang_reflect_Constructor),
    M("getDeclaredFields", "()[Ljava/lang/reflect/Field;", m_java_lang_Class__getDeclaredFields____aLjava_lang_reflect_Field),
    M("getFields", "()[Ljava/lang/reflect/Field;", m_java_lang_Class__getFields____aLjava_lang_reflect_Field),
    M("getDeclaredField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;", m_java_lang_Class__getDeclaredField__Ljava_lang_String__Ljava_lang_reflect_Field),
    M("getField", "(Ljava/lang/String;)Ljava/lang/reflect/Field;", m_java_lang_Class__getField__Ljava_lang_String__Ljava_lang_reflect_Field),
    M("newInstance", "()Ljava/lang/Object;", m_java_lang_Class__newInstance____Ljava_lang_Object),
    M("getEnumConstants", "()[Ljava/lang/Object;", m_java_lang_Class__getEnumConstants____aLjava_lang_Object),
    M("isEnum", "()Z", m_java_lang_Class__isEnum____Z),
    M("getModifiers", "()I", m_java_lang_Class__getModifiers____I),
    M("isPrimitive", "()Z", m_java_lang_Class__isPrimitive____Z),
    M("isAnnotationPresent", "(Ljava/lang/Class;)Z", m_java_lang_Class__isAnnotationPresent__Ljava_lang_Class__Z),
    M("getAnnotation", "(Ljava/lang/Class;)Ljava/lang/annotation/Annotation;", m_java_lang_Class__getAnnotation__Ljava_lang_Class__Ljava_lang_annotation_Annotation),
    M("getInterfaces", "()[Ljava/lang/Class;", m_java_lang_Class__getInterfaces____aLjava_lang_Class),
    M("getComponentType", "()Ljava/lang/Class;", m_java_lang_Class__getComponentType____Ljava_lang_Class),
    M("isArray", "()Z", m_java_lang_Class__isArray____Z),
    M("isInterface", "()Z", m_java_lang_Class__isInterface____Z),
    M("isAssignableFrom", "(Ljava/lang/Class;)Z", m_java_lang_Class__isAssignableFrom__Ljava_lang_Class__Z),
    M("hashCode", "()I", m_java_lang_Class__hashCode____I),
    M("getName", "()Ljava/lang/String;", m_java_lang_Class__getName____Ljava_lang_String),
    M("getSimpleName", "()Ljava/lang/String;", m_java_lang_Class__getSimpleName____Ljava_lang_String),
    M("isInstance", "(Ljava/lang/Object;)Z", m_java_lang_Class__isInstance__Ljava_lang_Object__Z),
    M("desiredAssertionStatus", "()Z", m_java_lang_Class__desiredAssertionStatus____Z),
    M("toString", "()Ljava/lang/String;", m_java_lang_Class__toString____Ljava_lang_String),
    M("getResourceAsStream", "(Ljava/lang/String;)Ljava/io/InputStream;",
      m_java_lang_Class__getResourceAsStream__Ljava_lang_String__Ljava_io_InputStream),
};
CLASS(CLASS_java_lang_Class, "java/lang/Class", &CLASS_java_lang_Object, sizeof(ClassObj), T_Class);

/* ===== java.lang.String ==================================================== */
static const jmethod T_String[] = {
    M("contentEquals", "(Ljava/lang/CharSequence;)Z", m_java_lang_String__contentEquals__Ljava_lang_CharSequence__Z),
    M("regionMatches", "(ZILjava/lang/String;II)Z", m_java_lang_String__regionMatches__ZILjava_lang_StringII__Z),
    M("regionMatches", "(ILjava/lang/String;II)Z", m_java_lang_String__regionMatches__ILjava_lang_StringII__Z),
    M("stripLeading", "()Ljava/lang/String;", m_java_lang_String__stripLeading____Ljava_lang_String),
    M("toLowerCase", "(Ljava/util/Locale;)Ljava/lang/String;", m_java_lang_String__toLowerCase__Ljava_util_Locale__Ljava_lang_String),
    M("toUpperCase", "(Ljava/util/Locale;)Ljava/lang/String;", m_java_lang_String__toUpperCase__Ljava_util_Locale__Ljava_lang_String),
    M("charAt", "(I)C", m_java_lang_String__charAt__I__C),
    M("length", "()I", m_java_lang_String__length____I),
    M("isEmpty", "()Z", m_java_lang_String__isEmpty____Z),
    M("hashCode", "()I", m_java_lang_String__hashCode____I),
    M("equals", "(Ljava/lang/Object;)Z", m_java_lang_String__equals__Ljava_lang_Object__Z),
    M("compareTo", "(Ljava/lang/String;)I", m_java_lang_String__compareTo__Ljava_lang_String__I),
    M("indexOf", "(I)I", m_java_lang_String__indexOf__I__I),
    M("indexOf", "(II)I", m_java_lang_String__indexOf__II__I),
    M("lastIndexOf", "(I)I", m_java_lang_String__lastIndexOf__I__I),
    M("startsWith", "(Ljava/lang/String;)Z", m_java_lang_String__startsWith__Ljava_lang_String__Z),
    M("substring", "(I)Ljava/lang/String;", m_java_lang_String__substring__I__Ljava_lang_String),
    M("substring", "(II)Ljava/lang/String;", m_java_lang_String__substring__II__Ljava_lang_String),
    M("concat", "(Ljava/lang/String;)Ljava/lang/String;", m_java_lang_String__concat__Ljava_lang_String__Ljava_lang_String),
    M("replace", "(CC)Ljava/lang/String;", m_java_lang_String__replace__CC__Ljava_lang_String),
    M("toLowerCase", "()Ljava/lang/String;", m_java_lang_String__toLowerCase____Ljava_lang_String),
    M("toUpperCase", "()Ljava/lang/String;", m_java_lang_String__toUpperCase____Ljava_lang_String),
    M("trim", "()Ljava/lang/String;", m_java_lang_String__trim____Ljava_lang_String),
    M("toString", "()Ljava/lang/String;", m_java_lang_String__toString____Ljava_lang_String),    M("indexOf", "(Ljava/lang/String;)I", m_java_lang_String__indexOf__Ljava_lang_String__I),
    M("indexOf", "(Ljava/lang/String;I)I", m_java_lang_String__indexOf__Ljava_lang_StringI__I),
    M("lastIndexOf", "(Ljava/lang/String;)I", m_java_lang_String__lastIndexOf__Ljava_lang_String__I),
    M("lastIndexOf", "(II)I", m_java_lang_String__lastIndexOf__II__I),
    M("contains", "(Ljava/lang/CharSequence;)Z", m_java_lang_String__contains__Ljava_lang_CharSequence__Z),
    M("endsWith", "(Ljava/lang/String;)Z", m_java_lang_String__endsWith__Ljava_lang_String__Z),
    M("startsWith", "(Ljava/lang/String;I)Z", m_java_lang_String__startsWith__Ljava_lang_StringI__Z),
    M("equalsIgnoreCase", "(Ljava/lang/String;)Z", m_java_lang_String__equalsIgnoreCase__Ljava_lang_String__Z),
    M("compareToIgnoreCase", "(Ljava/lang/String;)I", m_java_lang_String__compareToIgnoreCase__Ljava_lang_String__I),
    M("compareTo", "(Ljava/lang/Object;)I", m_java_lang_String__compareTo__Ljava_lang_Object__I),
    M("replace", "(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Ljava/lang/String;", m_java_lang_String__replace__Ljava_lang_CharSequenceLjava_lang_CharSequence__Ljava_lang_String),
    M("split", "(Ljava/lang/String;)[Ljava/lang/String;", m_java_lang_String__split__Ljava_lang_String__aLjava_lang_String),
    M("split", "(Ljava/lang/String;I)[Ljava/lang/String;", m_java_lang_String__split__Ljava_lang_StringI__aLjava_lang_String),
    M("replaceAll", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", m_java_lang_String__replaceAll__Ljava_lang_StringLjava_lang_String__Ljava_lang_String),
    M("toCharArray", "()[C", m_java_lang_String__toCharArray____aC),
    M("getChars", "(II[CI)V", m_java_lang_String__getChars__IIaCI__V),
    M("getBytes", "()[B", m_java_lang_String__getBytes____aB),
    M("getBytes", "(Ljava/nio/charset/Charset;)[B", m_java_lang_String__getBytes__Ljava_nio_charset_Charset__aB),
    M("getBytes", "(Ljava/lang/String;)[B", m_java_lang_String__getBytes__Ljava_lang_String__aB),
    M("intern", "()Ljava/lang/String;", m_java_lang_String__intern____Ljava_lang_String),
    M("stripTrailing", "()Ljava/lang/String;", m_java_lang_String__stripTrailing____Ljava_lang_String),
    M("strip", "()Ljava/lang/String;", m_java_lang_String__strip____Ljava_lang_String),
    M("isBlank", "()Z", m_java_lang_String__isBlank____Z),
    M("codePointAt", "(I)I", m_java_lang_String__codePointAt__I__I),
    M("subSequence", "(II)Ljava/lang/CharSequence;", m_java_lang_String__subSequence__II__Ljava_lang_CharSequence),
    M("repeat", "(I)Ljava/lang/String;", m_java_lang_String__repeat__I__Ljava_lang_String),
    M("replaceFirst", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", m_java_lang_String__replaceFirst__Ljava_lang_StringLjava_lang_String__Ljava_lang_String),
    M("matches", "(Ljava/lang/String;)Z", m_java_lang_String__matches__Ljava_lang_String__Z),
    M("formatted", "([Ljava/lang/Object;)Ljava/lang/String;", m_java_lang_String__formatted__aLjava_lang_Object__Ljava_lang_String),
};
static const jclass *const I_String[] = { &CLASS_java_lang_Comparable, &CLASS_java_lang_CharSequence, &CLASS_java_io_Serializable };
const jclass CLASS_java_lang_String = { "java/lang/String", &CLASS_java_lang_Object, (uint32_t)sizeof(StringObj),
    T_String, (uint32_t)(sizeof(T_String) / sizeof(T_String[0])), I_String, 3, 0, 0, 0, 0 };

/* ===== StringBuffer / StringBuilder ========================================= */
#define SB_TABLE(T, C)                                                                         \
D2(C, append__Ljava_lang_String__Ljava_lang_##C) D2(C, append__Ljava_lang_Object__Ljava_lang_##C) \
D2(C, append__C__Ljava_lang_##C) D2(C, append__I__Ljava_lang_##C) D2(C, append__J__Ljava_lang_##C) \
D2(C, append__Z__Ljava_lang_##C) D2(C, append__F__Ljava_lang_##C) D2(C, append__D__Ljava_lang_##C) \
D2(C, append__aC__Ljava_lang_##C) D2(C, deleteCharAt__I__Ljava_lang_##C) D2(C, charAt__I__C)     \
D2(C, length____I) D2(C, setCharAt__IC__V) D2(C, setLength__I__V) D2(C, toString____Ljava_lang_String) \
D2(C, insert__IC__Ljava_lang_##C) D2(C, insert__ILjava_lang_String__Ljava_lang_##C)              \
D2(C, insert__ILjava_lang_Object__Ljava_lang_##C)                                                \
D2(C, delete__II__Ljava_lang_##C) \
D2(C, reverse____Ljava_lang_##C) \
D2(C, isEmpty____Z) \
D2(C, append__Ljava_lang_CharSequence__Ljava_lang_##C) \
D2(C, append__Ljava_lang_CharSequenceII__Ljava_lang_##C) \
D2(C, substring__II__Ljava_lang_String) \
D2(C, substring__I__Ljava_lang_String) \
D2(C, indexOf__Ljava_lang_String__I) \
D2(C, append__aCII__Ljava_lang_##C) D2(C, ensureCapacity__I__V) D2(C, capacity____I) D2(C, trimToSize____V) \
D2(C, lastIndexOf__Ljava_lang_String__I) D2(C, lastIndexOf__Ljava_lang_StringI__I) D2(C, indexOf__Ljava_lang_StringI__I) \
D2(C, replace__IILjava_lang_String__Ljava_lang_##C) \
static const jmethod T[] = {                                                                     \
    M("append", "(Ljava/lang/String;)Ljava/lang/" #C ";", m_java_lang_##C##__append__Ljava_lang_String__Ljava_lang_##C), \
    M("append", "(Ljava/lang/Object;)Ljava/lang/" #C ";", m_java_lang_##C##__append__Ljava_lang_Object__Ljava_lang_##C), \
    M("append", "(C)Ljava/lang/" #C ";", m_java_lang_##C##__append__C__Ljava_lang_##C),         \
    M("append", "(I)Ljava/lang/" #C ";", m_java_lang_##C##__append__I__Ljava_lang_##C),         \
    M("append", "(J)Ljava/lang/" #C ";", m_java_lang_##C##__append__J__Ljava_lang_##C),         \
    M("append", "(Z)Ljava/lang/" #C ";", m_java_lang_##C##__append__Z__Ljava_lang_##C),         \
    M("append", "(F)Ljava/lang/" #C ";", m_java_lang_##C##__append__F__Ljava_lang_##C),         \
    M("append", "(D)Ljava/lang/" #C ";", m_java_lang_##C##__append__D__Ljava_lang_##C),         \
    M("append", "([C)Ljava/lang/" #C ";", m_java_lang_##C##__append__aC__Ljava_lang_##C),       \
    M("deleteCharAt", "(I)Ljava/lang/" #C ";", m_java_lang_##C##__deleteCharAt__I__Ljava_lang_##C), \
    M("charAt", "(I)C", m_java_lang_##C##__charAt__I__C),                                       \
    M("length", "()I", m_java_lang_##C##__length____I),                                         \
    M("setCharAt", "(IC)V", m_java_lang_##C##__setCharAt__IC__V),                               \
    M("setLength", "(I)V", m_java_lang_##C##__setLength__I__V),                                 \
    M("toString", "()Ljava/lang/String;", m_java_lang_##C##__toString____Ljava_lang_String),    \
    M("insert", "(IC)Ljava/lang/" #C ";", m_java_lang_##C##__insert__IC__Ljava_lang_##C),       \
    M("insert", "(ILjava/lang/String;)Ljava/lang/" #C ";", m_java_lang_##C##__insert__ILjava_lang_String__Ljava_lang_##C), \
    M("insert", "(ILjava/lang/Object;)Ljava/lang/" #C ";", m_java_lang_##C##__insert__ILjava_lang_Object__Ljava_lang_##C), \
    M("delete", "(II)Ljava/lang/" #C ";", m_java_lang_##C##__delete__II__Ljava_lang_##C), \
    M("reverse", "()Ljava/lang/" #C ";", m_java_lang_##C##__reverse____Ljava_lang_##C), \
    M("isEmpty", "()Z", m_java_lang_##C##__isEmpty____Z), \
    M("append", "(Ljava/lang/CharSequence;)Ljava/lang/" #C ";", m_java_lang_##C##__append__Ljava_lang_CharSequence__Ljava_lang_##C), \
    M("append", "(Ljava/lang/CharSequence;II)Ljava/lang/" #C ";", m_java_lang_##C##__append__Ljava_lang_CharSequenceII__Ljava_lang_##C), \
    M("substring", "(II)Ljava/lang/String;", m_java_lang_##C##__substring__II__Ljava_lang_String), \
    M("substring", "(I)Ljava/lang/String;", m_java_lang_##C##__substring__I__Ljava_lang_String), \
    M("indexOf", "(Ljava/lang/String;)I", m_java_lang_##C##__indexOf__Ljava_lang_String__I), \
    M("append", "([CII)Ljava/lang/" #C ";", m_java_lang_##C##__append__aCII__Ljava_lang_##C), \
    M("ensureCapacity", "(I)V", m_java_lang_##C##__ensureCapacity__I__V), \
    M("capacity", "()I", m_java_lang_##C##__capacity____I), \
    M("trimToSize", "()V", m_java_lang_##C##__trimToSize____V), \
    M("lastIndexOf", "(Ljava/lang/String;)I", m_java_lang_##C##__lastIndexOf__Ljava_lang_String__I), \
    M("lastIndexOf", "(Ljava/lang/String;I)I", m_java_lang_##C##__lastIndexOf__Ljava_lang_StringI__I), \
    M("indexOf", "(Ljava/lang/String;I)I", m_java_lang_##C##__indexOf__Ljava_lang_StringI__I), \
    M("replace", "(IILjava/lang/String;)Ljava/lang/" #C ";", m_java_lang_##C##__replace__IILjava_lang_String__Ljava_lang_##C), \
};
#define D2(C, rest) extern void m_java_lang_##C##__##rest(void);
static const jclass *const I_SB[] = { &CLASS_java_lang_CharSequence };
SB_TABLE(T_StringBuffer, StringBuffer)
SB_TABLE(T_StringBuilder, StringBuilder)
#undef D2
const jclass CLASS_java_lang_StringBuffer = { "java/lang/StringBuffer", &CLASS_java_lang_Object, (uint32_t)sizeof(StringBufferObj), T_StringBuffer, (uint32_t)(sizeof(T_StringBuffer) / sizeof(T_StringBuffer[0])), I_SB, 1, 0, 0, 0, 0 };
const jclass CLASS_java_lang_StringBuilder = { "java/lang/StringBuilder", &CLASS_java_lang_Object, (uint32_t)sizeof(StringBufferObj), T_StringBuilder, (uint32_t)(sizeof(T_StringBuilder) / sizeof(T_StringBuilder[0])), I_SB, 1, 0, 0, 0, 0 };

/* String.CASE_INSENSITIVE_ORDER: reached through Comparator.compare by name */
extern void j_string_cio_compare(void);
static const jmethod T_StringCIO[] = {
    M("compare", "(Ljava/lang/Object;Ljava/lang/Object;)I", j_string_cio_compare),
};
CLASS(CLASS_java_lang_String_CaseInsensitiveComparator, "java/lang/String$CaseInsensitiveComparator", &CLASS_java_lang_Object, sizeof(jobject), T_StringCIO);

/* ===== boxes: one table serves every numeric box ============================ */
static const jmethod T_Box[] = {
    M("intValue", "()I", m_java_lang_Number__intValue____I),
    M("longValue", "()J", m_java_lang_Number__longValue____J),
    M("floatValue", "()F", m_java_lang_Number__floatValue____F),
    M("doubleValue", "()D", m_java_lang_Number__doubleValue____D),
    M("shortValue", "()S", m_java_lang_Short__shortValue____S),
    M("byteValue", "()B", m_java_lang_Byte__byteValue____B),
    M("booleanValue", "()Z", m_java_lang_Boolean__booleanValue____Z),
    M("charValue", "()C", m_java_lang_Character__charValue____C),
    M("hashCode", "()I", m_java_lang_Number__hashCode____I),
    M("equals", "(Ljava/lang/Object;)Z", m_java_lang_Number__equals__Ljava_lang_Object__Z),
    M("toString", "()Ljava/lang/String;", m_java_lang_Number__toString____Ljava_lang_String),    M("isNaN", "()Z", m_java_lang_Double__isNaN____Z),
    M("isInfinite", "()Z", m_java_lang_Double__isInfinite____Z),
    M("compareTo", "(Ljava/lang/Double;)I", m_java_lang_Double__compareTo__Ljava_lang_Double__I),
    M("compareTo", "(Ljava/lang/Integer;)I", j_box_compare), M("compareTo", "(Ljava/lang/Long;)I", j_box_compare),
    M("compareTo", "(Ljava/lang/Float;)I", j_box_compare), M("compareTo", "(Ljava/lang/Boolean;)I", j_box_compare),
    M("compareTo", "(Ljava/lang/Character;)I", j_box_compare), M("compareTo", "(Ljava/lang/Short;)I", j_box_compare),
    M("compareTo", "(Ljava/lang/Byte;)I", j_box_compare), M("compareTo", "(Ljava/lang/Object;)I", j_box_compare),
};
static const jclass *const I_Box[] = { &CLASS_java_lang_Comparable, &CLASS_java_io_Serializable };
CLASS0(CLASS_java_lang_Number, "java/lang/Number", &CLASS_java_lang_Object, sizeof(jobject));
const jclass CLASS_java_lang_Integer = { "java/lang/Integer", &CLASS_java_lang_Number, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };
const jclass CLASS_java_lang_Long = { "java/lang/Long", &CLASS_java_lang_Number, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };
const jclass CLASS_java_lang_Float = { "java/lang/Float", &CLASS_java_lang_Number, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };
const jclass CLASS_java_lang_Double = { "java/lang/Double", &CLASS_java_lang_Number, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };
const jclass CLASS_java_lang_Short = { "java/lang/Short", &CLASS_java_lang_Number, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };
const jclass CLASS_java_lang_Byte = { "java/lang/Byte", &CLASS_java_lang_Number, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };
const jclass CLASS_java_lang_Boolean = { "java/lang/Boolean", &CLASS_java_lang_Object, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };
const jclass CLASS_java_lang_Character = { "java/lang/Character", &CLASS_java_lang_Object, (uint32_t)sizeof(BoxObj), T_Box, (uint32_t)(sizeof(T_Box) / sizeof(T_Box[0])), I_Box, 2, 0, 0, 0, 0 };

/* ===== misc java.lang ======================================================= */
static const jmethod T_Runtime[] = {
    M("freeMemory", "()J", m_java_lang_Runtime__freeMemory____J),
    M("totalMemory", "()J", m_java_lang_Runtime__totalMemory____J),
    M("addShutdownHook", "(Ljava/lang/Thread;)V", m_java_lang_Runtime__addShutdownHook__Ljava_lang_Thread__V),
    M("removeShutdownHook", "(Ljava/lang/Thread;)Z", m_java_lang_Runtime__removeShutdownHook__Ljava_lang_Thread__Z),
    M("availableProcessors", "()I", m_java_lang_Runtime__availableProcessors____I),
    M("maxMemory", "()J", m_java_lang_Runtime__maxMemory____J),
    M("gc", "()V", m_java_lang_Runtime__gc____V),
    M("exit", "(I)V", m_java_lang_Runtime__exit__I__V),
    M("halt", "(I)V", m_java_lang_Runtime__halt__I__V),
    M("exec", "(Ljava/lang/String;)Ljava/lang/Process;", m_java_lang_Runtime__exec__Ljava_lang_String__Ljava_lang_Process),
    M("exec", "([Ljava/lang/String;)Ljava/lang/Process;", m_java_lang_Runtime__exec__aLjava_lang_String__Ljava_lang_Process),
};
CLASS(CLASS_java_lang_Runtime, "java/lang/Runtime", &CLASS_java_lang_Object, sizeof(jobject), T_Runtime);

static const jmethod T_Thread[] = {
    M("getName", "()Ljava/lang/String;", m_java_lang_Thread__getName____Ljava_lang_String),
    M("getStackTrace", "()[Ljava/lang/StackTraceElement;", m_java_lang_Thread__getStackTrace____aLjava_lang_StackTraceElement),
    M("isInterrupted", "()Z", m_java_lang_Thread__isInterrupted____Z),
    M("interrupt", "()V", m_java_lang_Thread__interrupt____V),
    M("isDaemon", "()Z", m_java_lang_Thread__isDaemon____Z),
    M("setDaemon", "(Z)V", m_java_lang_Thread__setDaemon__Z__V),
    M("setName", "(Ljava/lang/String;)V", m_java_lang_Thread__setName__Ljava_lang_String__V),
    M("isAlive", "()Z", m_java_lang_Thread__isAlive____Z),
    M("getId", "()J", m_java_lang_Thread__getId____J),
    M("threadId", "()J", m_java_lang_Thread__threadId____J),
    M("start", "()V", m_java_lang_Thread__start____V),
    M("run", "()V", m_java_lang_Thread__run____V),
    M("setPriority", "(I)V", m_java_lang_Thread__setPriority__I__V),
    M("join", "()V", m_java_lang_Thread__join____V),
    M("getContextClassLoader", "()Ljava/lang/ClassLoader;", m_java_lang_Thread__getContextClassLoader____Ljava_lang_ClassLoader),
    M("setContextClassLoader", "(Ljava/lang/ClassLoader;)V", m_java_lang_Thread__setContextClassLoader__Ljava_lang_ClassLoader__V),
    M("join", "(J)V", m_java_lang_Thread__join__J__V),
    M("getPriority", "()I", m_java_lang_Thread__getPriority____I),
    M("setUncaughtExceptionHandler", "(Ljava/lang/Thread$UncaughtExceptionHandler;)V", m_java_lang_Thread__setUncaughtExceptionHandler__Ljava_lang_Thread_UncaughtExceptionHandler__V),
    M("getUncaughtExceptionHandler", "()Ljava/lang/Thread$UncaughtExceptionHandler;", m_java_lang_Thread__getUncaughtExceptionHandler____Ljava_lang_Thread_UncaughtExceptionHandler),
};
CLASS(CLASS_java_lang_Thread, "java/lang/Thread", &CLASS_java_lang_Object, sizeof(ThreadObj), T_Thread);

static const jmethod T_Enum[] = {
    M("name", "()Ljava/lang/String;", m_java_lang_Enum__name____Ljava_lang_String),
    M("toString", "()Ljava/lang/String;", m_java_lang_Enum__toString____Ljava_lang_String),
    M("ordinal", "()I", m_java_lang_Enum__ordinal____I),
    M("getDeclaringClass", "()Ljava/lang/Class;", m_java_lang_Enum__getDeclaringClass____Ljava_lang_Class),
    M("compareTo", "(Ljava/lang/Enum;)I", m_java_lang_Enum__compareTo__Ljava_lang_Enum__I),
    M("compareTo", "(Ljava/lang/Object;)I", m_java_lang_Enum__compareTo__Ljava_lang_Enum__I),
};
CLASS(CLASS_java_lang_Enum, "java/lang/Enum", &CLASS_java_lang_Object, sizeof(EnumObj), T_Enum);
CLASS0(CLASS_java_lang_Record, "java/lang/Record", &CLASS_java_lang_Object, sizeof(jobject));
CLASS0(CLASS_java_util_Objects, "java/util/Objects", &CLASS_java_lang_Object, sizeof(jobject));
CLASS0(CLASS_java_lang_Math, "java/lang/Math", &CLASS_java_lang_Object, sizeof(jobject));
CLASS0(CLASS_java_lang_System, "java/lang/System", &CLASS_java_lang_Object, sizeof(jobject));

/* ===== java.util ============================================================ */
static const jmethod T_Random[] = {
    M("nextInt", "(I)I", m_java_util_Random__nextInt__I__I),
    M("nextLong", "()J", m_java_util_Random__nextLong____J),
    M("nextDouble", "()D", m_java_util_Random__nextDouble____D),
    M("nextFloat", "()F", m_java_util_Random__nextFloat____F),
    M("nextBoolean", "()Z", m_java_util_Random__nextBoolean____Z),
    M("setSeed", "(J)V", m_java_util_Random__setSeed__J__V),
    M("nextInt", "()I", m_java_util_Random__nextInt____I),
};
CLASS(CLASS_java_util_Random, "java/util/Random", &CLASS_java_lang_Object, sizeof(RandomObj), T_Random);

static const jmethod T_Vector[] = {
    M("setElementAt", "(Ljava/lang/Object;I)V", m_java_util_Vector__setElementAt__Ljava_lang_ObjectI__V),
    M("addElement", "(Ljava/lang/Object;)V", m_java_util_Vector__addElement__Ljava_lang_Object__V),
    M("elementAt", "(I)Ljava/lang/Object;", m_java_util_Vector__elementAt__I__Ljava_lang_Object),
    M("size", "()I", m_java_util_Vector__size____I),
};
CLASS(CLASS_java_util_Vector, "java/util/Vector", &CLASS_java_lang_Object, sizeof(VectorObj), T_Vector);

/* ===== java.io.PrintStream =================================================== */
static const jmethod T_PrintStream[] = {
    M("write", "(I)V", m_java_io_PrintStream__write__I__V),
    M("write", "([BII)V", m_java_io_PrintStream__write__aBII__V),
    M("close", "()V", m_java_io_PrintStream__close____V),
    M("println", "(Ljava/lang/String;)V", m_java_io_PrintStream__println__Ljava_lang_String__V),
    M("print", "(Ljava/lang/String;)V", m_java_io_PrintStream__print__Ljava_lang_String__V),
    M("println", "(Ljava/lang/Object;)V", m_java_io_PrintStream__println__Ljava_lang_Object__V),
    M("print", "(Ljava/lang/Object;)V", m_java_io_PrintStream__print__Ljava_lang_Object__V),
    M("println", "()V", m_java_io_PrintStream__println____V),
    M("println", "(I)V", m_java_io_PrintStream__println__I__V),
    M("print", "(I)V", m_java_io_PrintStream__print__I__V),
    M("println", "(J)V", m_java_io_PrintStream__println__J__V),
    M("print", "(J)V", m_java_io_PrintStream__print__J__V),
    M("println", "(Z)V", m_java_io_PrintStream__println__Z__V),
    M("print", "(Z)V", m_java_io_PrintStream__print__Z__V),
    M("println", "(C)V", m_java_io_PrintStream__println__C__V),
    M("print", "(C)V", m_java_io_PrintStream__print__C__V),
    M("println", "(F)V", m_java_io_PrintStream__println__F__V),
    M("print", "(F)V", m_java_io_PrintStream__print__F__V),
    M("println", "(D)V", m_java_io_PrintStream__println__D__V),
    M("print", "(D)V", m_java_io_PrintStream__print__D__V),
    M("flush", "()V", m_java_io_PrintStream__flush____V),
};
CLASS(CLASS_java_io_PrintStream, "java/io/PrintStream", &CLASS_java_lang_Object, sizeof(PrintStreamObj), T_PrintStream);

/* ===== Throwable hierarchy ================================================= */
static const jmethod T_Throwable[] = {
    M("getStackTrace", "()[Ljava/lang/StackTraceElement;", m_java_lang_Throwable__getStackTrace____aLjava_lang_StackTraceElement),
    M("getSuppressed", "()[Ljava/lang/Throwable;", m_java_lang_Throwable__getSuppressed____aLjava_lang_Throwable),
    M("setStackTrace", "([Ljava/lang/StackTraceElement;)V", m_java_lang_Throwable__setStackTrace__aLjava_lang_StackTraceElement__V),
    M("printStackTrace", "(Ljava/io/PrintStream;)V", m_java_lang_Throwable__printStackTrace__Ljava_io_PrintStream__V),
    M("printStackTrace", "(Ljava/io/PrintWriter;)V", m_java_lang_Throwable__printStackTrace__Ljava_io_PrintWriter__V),
    M("toString", "()Ljava/lang/String;", m_java_lang_Throwable__toString____Ljava_lang_String),
    M("getMessage", "()Ljava/lang/String;", m_java_lang_Throwable__getMessage____Ljava_lang_String),
    M("getLocalizedMessage", "()Ljava/lang/String;", m_java_lang_Throwable__getLocalizedMessage____Ljava_lang_String),
    M("getCause", "()Ljava/lang/Throwable;", m_java_lang_Throwable__getCause____Ljava_lang_Throwable),
    M("initCause", "(Ljava/lang/Throwable;)Ljava/lang/Throwable;", m_java_lang_Throwable__initCause__Ljava_lang_Throwable__Ljava_lang_Throwable),
    M("fillInStackTrace", "()Ljava/lang/Throwable;", m_java_lang_Throwable__fillInStackTrace____Ljava_lang_Throwable),
    M("addSuppressed", "(Ljava/lang/Throwable;)V", m_java_lang_Throwable__addSuppressed__Ljava_lang_Throwable__V),
    M("printStackTrace", "()V", m_java_lang_Throwable__printStackTrace____V),
};
#define EXC(sym, nm, sup) CLASS0(sym, nm, sup, sizeof(ThrowableObj))
CLASS(CLASS_java_lang_Throwable, "java/lang/Throwable", &CLASS_java_lang_Object, sizeof(ThrowableObj), T_Throwable);
EXC(CLASS_java_lang_Exception, "java/lang/Exception", &CLASS_java_lang_Throwable);
EXC(CLASS_java_lang_RuntimeException, "java/lang/RuntimeException", &CLASS_java_lang_Exception);
EXC(CLASS_java_lang_IllegalArgumentException, "java/lang/IllegalArgumentException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_NumberFormatException, "java/lang/NumberFormatException", &CLASS_java_lang_IllegalArgumentException);
EXC(CLASS_java_lang_IllegalStateException, "java/lang/IllegalStateException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_UnsupportedOperationException, "java/lang/UnsupportedOperationException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_ArithmeticException, "java/lang/ArithmeticException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_NullPointerException, "java/lang/NullPointerException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_ClassCastException, "java/lang/ClassCastException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_IndexOutOfBoundsException, "java/lang/IndexOutOfBoundsException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_ArrayIndexOutOfBoundsException, "java/lang/ArrayIndexOutOfBoundsException", &CLASS_java_lang_IndexOutOfBoundsException);
EXC(CLASS_java_lang_StringIndexOutOfBoundsException, "java/lang/StringIndexOutOfBoundsException", &CLASS_java_lang_IndexOutOfBoundsException);
EXC(CLASS_java_lang_NegativeArraySizeException, "java/lang/NegativeArraySizeException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_ArrayStoreException, "java/lang/ArrayStoreException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_SecurityException, "java/lang/SecurityException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_MatchException, "java/lang/MatchException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_IllegalMonitorStateException, "java/lang/IllegalMonitorStateException", &CLASS_java_lang_RuntimeException);
EXC(CLASS_java_lang_IllegalThreadStateException, "java/lang/IllegalThreadStateException", &CLASS_java_lang_IllegalArgumentException);
EXC(CLASS_java_lang_InterruptedException, "java/lang/InterruptedException", &CLASS_java_lang_Exception);
EXC(CLASS_java_lang_CloneNotSupportedException, "java/lang/CloneNotSupportedException", &CLASS_java_lang_Exception);
EXC(CLASS_java_io_IOException, "java/io/IOException", &CLASS_java_lang_Exception);
EXC(CLASS_java_lang_Error, "java/lang/Error", &CLASS_java_lang_Throwable);
EXC(CLASS_java_lang_OutOfMemoryError, "java/lang/OutOfMemoryError", &CLASS_java_lang_Error);
EXC(CLASS_java_lang_AssertionError, "java/lang/AssertionError", &CLASS_java_lang_Error);
EXC(CLASS_java_lang_LinkageError, "java/lang/LinkageError", &CLASS_java_lang_Error);
EXC(CLASS_java_lang_IncompatibleClassChangeError, "java/lang/IncompatibleClassChangeError", &CLASS_java_lang_LinkageError);
EXC(CLASS_java_lang_UnsatisfiedLinkError, "java/lang/UnsatisfiedLinkError", &CLASS_java_lang_LinkageError);
EXC(CLASS_java_lang_NoClassDefFoundError, "java/lang/NoClassDefFoundError", &CLASS_java_lang_LinkageError);
EXC(CLASS_java_lang_NoSuchMethodError, "java/lang/NoSuchMethodError", &CLASS_java_lang_IncompatibleClassChangeError);
EXC(CLASS_java_lang_NoSuchFieldError, "java/lang/NoSuchFieldError", &CLASS_java_lang_IncompatibleClassChangeError);
EXC(CLASS_java_lang_AbstractMethodError, "java/lang/AbstractMethodError", &CLASS_java_lang_IncompatibleClassChangeError);
EXC(CLASS_java_lang_ExceptionInInitializerError, "java/lang/ExceptionInInitializerError", &CLASS_java_lang_LinkageError);

/* ===== array classes ======================================================= */
/* primitive types, as Class objects (int.class, Integer.TYPE) and as the
 * component types of the primitive arrays */
#define PRIM(n) const jclass PRIM_##n = { #n, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0 }
PRIM(boolean); PRIM(byte); PRIM(char); PRIM(short); PRIM(int); PRIM(long); PRIM(float); PRIM(double); PRIM(void);
#define ARRCLASS(sym, nm, el, at) \
    const jclass sym = { nm, &CLASS_java_lang_Object, 0, 0, 0, 0, 0, el, (at), 0, 0 }
ARRCLASS(CLASS_array_boolean, "[Z", &PRIM_boolean, J_AT_Z);
ARRCLASS(CLASS_array_byte,    "[B", &PRIM_byte, J_AT_B);
ARRCLASS(CLASS_array_char,    "[C", &PRIM_char, J_AT_C);
ARRCLASS(CLASS_array_short,   "[S", &PRIM_short, J_AT_S);
ARRCLASS(CLASS_array_int,     "[I", &PRIM_int, J_AT_I);
ARRCLASS(CLASS_array_long,    "[J", &PRIM_long, J_AT_J);
ARRCLASS(CLASS_array_float,   "[F", &PRIM_float, J_AT_F);
ARRCLASS(CLASS_array_double,  "[D", &PRIM_double, J_AT_D);
ARRCLASS(CLASS_array_ref,     "[Ljava/lang/Object;", &CLASS_java_lang_Object, J_AT_REF);
