/*
 * locale.c -- java.util.Locale: a language and a country, nothing else.
 * The default is en_US (setDefault changes what getDefault returns).
 * ponytail: no variants, scripts or display names; formatting elsewhere in
 * the runtime ignores the locale.
 */
#include "jvm/runtime.h"
#include <stdio.h>

typedef struct LocaleObj { jobject hdr; jref lang, country; } LocaleObj;
extern const jclass CLASS_java_util_Locale;
extern jref S_java_util_Locale__US__Ljava_util_Locale;
static jref g_default;              /* in data: scanned */

jref j_locale_new(const char *lang, const char *country) {
    LocaleObj *l = (LocaleObj *)j_new(&CLASS_java_util_Locale);
    l->lang = j_string_from_utf8(lang, -1);
    l->country = j_string_from_utf8(country, -1);
    return (jref)l;
}
static jref lower(jref s) {
    jref m_java_lang_String__toLowerCase____Ljava_lang_String(jref);
    return s ? m_java_lang_String__toLowerCase____Ljava_lang_String(s) : j_strlit("");
}
static jref upper(jref s) {
    jref m_java_lang_String__toUpperCase____Ljava_lang_String(jref);
    return s ? m_java_lang_String__toUpperCase____Ljava_lang_String(s) : j_strlit("");
}
void m_java_util_Locale___init___Ljava_lang_String__V(jref t, jref lang) {
    if (!lang) { j_throw_npe(); return; }
    ((LocaleObj *)t)->lang = lower(lang); ((LocaleObj *)t)->country = j_strlit("");
}
void m_java_util_Locale___init___Ljava_lang_StringLjava_lang_String__V(jref t, jref lang, jref c) {
    if (!lang || !c) { j_throw_npe(); return; }
    ((LocaleObj *)t)->lang = lower(lang); ((LocaleObj *)t)->country = upper(c);
}
void m_java_util_Locale___init___Ljava_lang_StringLjava_lang_StringLjava_lang_String__V(jref t, jref lang, jref c, jref v) {
    (void)v; m_java_util_Locale___init___Ljava_lang_StringLjava_lang_String__V(t, lang, c);
}
jref m_java_util_Locale__of__Ljava_lang_String__Ljava_util_Locale(jref lang) {
    jref l = j_new(&CLASS_java_util_Locale);
    m_java_util_Locale___init___Ljava_lang_String__V(l, lang);
    return J_EXC ? 0 : l;
}
jref m_java_util_Locale__of__Ljava_lang_StringLjava_lang_String__Ljava_util_Locale(jref lang, jref c) {
    jref l = j_new(&CLASS_java_util_Locale);
    m_java_util_Locale___init___Ljava_lang_StringLjava_lang_String__V(l, lang, c);
    return J_EXC ? 0 : l;
}
jref m_java_util_Locale__getDefault____Ljava_util_Locale(void) {
    return g_default ? g_default : S_java_util_Locale__US__Ljava_util_Locale;
}
jref m_java_util_Locale__getDefault__Ljava_util_Locale_Category__Ljava_util_Locale(jref cat) {
    (void)cat; return m_java_util_Locale__getDefault____Ljava_util_Locale();
}
void m_java_util_Locale__setDefault__Ljava_util_Locale__V(jref l) {
    if (!l) { j_throw_npe(); return; }
    g_default = l;
}
static jref getLanguage(jref t) { return ((LocaleObj *)t)->lang; }
static jref getCountry(jref t) { return ((LocaleObj *)t)->country; }
static jref toString(jref t) {
    LocaleObj *l = (LocaleObj *)t;
    if (j_string_length(l->country) == 0) return l->lang;
    jref sb = j_cat_begin();
    j_cat_str(sb, l->lang); j_cat_utf8(sb, "_"); j_cat_str(sb, l->country);
    return j_cat_end(sb);
}
static jref toLanguageTag(jref t) {
    LocaleObj *l = (LocaleObj *)t;
    if (j_string_length(l->lang) == 0) return j_strlit("und");
    if (j_string_length(l->country) == 0) return l->lang;
    jref sb = j_cat_begin();
    j_cat_str(sb, l->lang); j_cat_utf8(sb, "-"); j_cat_str(sb, l->country);
    return j_cat_end(sb);
}
static jint equals(jref t, jref o) {
    return o && o->cls == t->cls && j_equals(((LocaleObj *)t)->lang, ((LocaleObj *)o)->lang) &&
           j_equals(((LocaleObj *)t)->country, ((LocaleObj *)o)->country);
}
static jint hashCode(jref t) { return j_hashcode(((LocaleObj *)t)->lang) * 31 + j_hashcode(((LocaleObj *)t)->country); }

#define M(n, d, f) { n, d, (void *)&f }
static const jmethod T_Locale[] = {
    M("getLanguage", "()Ljava/lang/String;", getLanguage), M("getCountry", "()Ljava/lang/String;", getCountry),
    M("toString", "()Ljava/lang/String;", toString), M("toLanguageTag", "()Ljava/lang/String;", toLanguageTag),
    M("equals", "(Ljava/lang/Object;)Z", equals), M("hashCode", "()I", hashCode),
};
const jclass CLASS_java_util_Locale = { "java/util/Locale", &CLASS_java_lang_Object, sizeof(LocaleObj),
    T_Locale, (uint32_t)(sizeof T_Locale / sizeof T_Locale[0]), 0, 0, 0, 0, 0, 0 };
