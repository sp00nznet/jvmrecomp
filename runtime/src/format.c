/*
 * format.c -- String.format / String.formatted: java.util.Formatter's common
 * subset, %[index$][flags][width][.precision]conversion with conversions
 * d s S c b B f e E g G x X o n % and flags - 0 + space , #.
 * %f rounds half up on the exact decimal value, as Formatter does.
 * ponytail: the Locale is ignored (always ROOT-like); no %t dates, no %h.
 */
#include "jvm/runtime.h"
#include <stdio.h>
#include <math.h>

jref m_java_lang_String__toUpperCase____Ljava_lang_String(jref this_);

static int box_long(jref o, jlong *out) {
    if (!o) return 0;
    const jclass *c = o->cls;
    if (c == &CLASS_java_lang_Long) { *out = ((BoxObj *)o)->v.j; return 2; }
    if (c == &CLASS_java_lang_Integer) { *out = ((BoxObj *)o)->v.i; return 1; }
    if (c == &CLASS_java_lang_Short) { *out = ((BoxObj *)o)->v.i; return 3; }
    if (c == &CLASS_java_lang_Byte) { *out = ((BoxObj *)o)->v.i; return 4; }
    return 0;
}

static int box_double(jref o, jdouble *out) {
    if (!o) return 0;
    if (o->cls == &CLASS_java_lang_Double) { *out = ((BoxObj *)o)->v.d; return 1; }
    if (o->cls == &CLASS_java_lang_Float) { *out = ((BoxObj *)o)->v.f; return 1; }
    return 0;
}

/* v to prec decimals, half up on the exact value */
static void fixed_half_up(char *out, size_t n, jdouble v, int prec) {
    char buf[420];
    int neg = signbit(v) != 0;
    snprintf(buf, sizeof buf, "%.*f", prec + 30, fabs(v));   /* digits enough to see a tie */
    char *dot = strchr(buf, '.');
    size_t ip = (size_t)(dot - buf);
    int up = buf[ip + 1 + prec] >= '5';
    buf[prec > 0 ? ip + 1 + prec : ip] = 0;
    if (up) {
        int i = (int)strlen(buf) - 1;
        for (; i >= 0; i--) {
            if (buf[i] == '.') continue;
            if (buf[i] == '9') { buf[i] = '0'; continue; }
            buf[i]++;
            break;
        }
        if (i < 0) { memmove(buf + 1, buf, strlen(buf) + 1); buf[0] = '1'; }
    }
    int zero = 1;
    for (char *p = buf; *p; p++) if (*p >= '1' && *p <= '9') zero = 0;
    snprintf(out, n, "%s%s", neg && !zero ? "-" : "", buf);
}

/* 1234567.5 -> 1,234,567.5 */
static void group_digits(char *s, size_t n) {
    char tmp[600];
    char *start = s + (s[0] == '-' || s[0] == '+' || s[0] == ' ');
    char *end = start;
    while (*end >= '0' && *end <= '9') end++;
    int digits = (int)(end - start), o = 0;
    for (char *p = s; p < start; p++) tmp[o++] = *p;
    for (int i = 0; i < digits; i++) {
        if (i && (digits - i) % 3 == 0) tmp[o++] = ',';
        tmp[o++] = start[i];
    }
    snprintf(tmp + o, sizeof tmp - (size_t)o, "%s", end);
    snprintf(s, n, "%s", tmp);
}

static void iae(const char *what, int c) {
    char m[80];
    snprintf(m, sizeof m, what, c);
    j_throw_class(&CLASS_java_lang_IllegalArgumentException, m);
}

static jref java_format(jref fmt, jref args) {
    if (!fmt) { j_throw_npe(); return 0; }
    StringObj *f = (StringObj *)fmt;
    ArrayObj *av = (ArrayObj *)args;
    jint nargs = av ? av->length : 0;
    jref *argv = av ? (jref *)J_ARRDATA(av) : 0;
    jref sb = j_cat_begin();
    int next = 0;
    jint len = f->length;
#define AT(k) ((k) < len ? f->chars[k] : 0)
    for (jint i = 0; i < len; i++) {
        jchar ch = f->chars[i];
        if (ch != '%') { j_cat_C(sb, ch); continue; }
        i++;
        int idx = -1, k = i, num = 0, have = 0;
        while (AT(k) >= '0' && AT(k) <= '9') { num = num * 10 + (AT(k) - '0'); k++; have = 1; }
        if (have && AT(k) == '$') { idx = num - 1; i = k + 1; }
        int left = 0, zero = 0, plus = 0, space = 0, comma = 0, alt = 0;
        for (;; i++) {
            jchar c = AT(i);
            if (c == '-') left = 1; else if (c == '0') zero = 1; else if (c == '+') plus = 1;
            else if (c == ' ') space = 1; else if (c == ',') comma = 1; else if (c == '#') alt = 1;
            else break;
        }
        int width = 0, prec = -1;
        while (AT(i) >= '0' && AT(i) <= '9') { width = width * 10 + (AT(i) - '0'); i++; }
        if (AT(i) == '.') { prec = 0; i++; while (AT(i) >= '0' && AT(i) <= '9') { prec = prec * 10 + (AT(i) - '0'); i++; } }
        jchar conv = AT(i);
        if (conv == '%') { j_cat_C(sb, '%'); continue; }
        if (conv == 'n') { j_cat_C(sb, '\n'); continue; }
        int ai = idx >= 0 ? idx : next++;
        if (ai >= nargs) { iae("Format specifier '%%%c'", conv); return 0; }
        jref a = argv[ai];
        char body[600];
        body[0] = 0;
        jref str = 0;
        jlong lv;
        jdouble dv;
        int numeric = 0;
        switch (conv) {
        case 'd':
            if (!a) { snprintf(body, sizeof body, "null"); break; }
            if (!box_long(a, &lv)) { iae("d != %c", '?'); return 0; }
            snprintf(body, sizeof body, "%s%lld", lv >= 0 ? (plus ? "+" : space ? " " : "") : "", (long long)lv);
            if (comma) group_digits(body, sizeof body);
            numeric = 1;
            break;
        case 'x': case 'X': case 'o': {
            int kind = box_long(a, &lv);
            if (!kind) { snprintf(body, sizeof body, "null"); break; }
            uint64_t u = kind == 2 ? (uint64_t)lv : kind == 1 ? (uint64_t)(uint32_t)lv
                       : kind == 3 ? (uint64_t)(uint16_t)lv : (uint64_t)(uint8_t)lv;
            const char *pre = alt ? (conv == 'o' ? "0" : conv == 'x' ? "0x" : "0X") : "";
            snprintf(body, sizeof body, conv == 'o' ? "%s%llo" : conv == 'x' ? "%s%llx" : "%s%llX",
                     pre, (unsigned long long)u);
            numeric = 1;
            break; }
        case 'f': case 'e': case 'E': case 'g': case 'G':
            if (!box_double(a, &dv)) {
                if (!a) { snprintf(body, sizeof body, "null"); break; }
                iae("%c != java.lang.Integer", conv); return 0;
            }
            if (prec < 0) prec = 6;
            if (dv != dv) { snprintf(body, sizeof body, "NaN"); break; }
            if (isinf(dv)) { snprintf(body, sizeof body, "%s", dv > 0 ? (plus ? "+Infinity" : "Infinity") : "-Infinity"); break; }
            numeric = 1;
            if (conv == 'f') {
                fixed_half_up(body, sizeof body, dv, prec);
            } else if (conv == 'e' || conv == 'E') {
                snprintf(body, sizeof body, conv == 'e' ? "%.*e" : "%.*E", prec, dv);
            } else {
                int p = prec == 0 ? 1 : prec;
                char tmp[420];
                snprintf(tmp, sizeof tmp, "%.*e", p - 1, fabs(dv));
                jdouble r = strtod(tmp, 0);
                if (r != 0 && (r < 1e-4 || r >= pow(10, p))) {
                    snprintf(body, sizeof body, conv == 'g' ? "%.*e" : "%.*E", p - 1, dv);
                } else {
                    int e10 = r == 0 ? 0 : (int)floor(log10(r));
                    fixed_half_up(body, sizeof body, dv, p - 1 - e10 > 0 ? p - 1 - e10 : 0);
                }
            }
            if (comma) group_digits(body, sizeof body);
            if (body[0] != '-' && (plus || space)) {
                memmove(body + 1, body, strlen(body) + 1);
                body[0] = plus ? '+' : ' ';
            }
            break;
        case 'c': {
            if (!a) { snprintf(body, sizeof body, "null"); break; }
            jchar c1 = (jchar)((BoxObj *)a)->v.i;
            str = j_string_from_chars(&c1, 1);
            break; }
        case 'b': case 'B':
            snprintf(body, sizeof body, "%s", !a ? "false"
                     : a->cls == &CLASS_java_lang_Boolean ? (((BoxObj *)a)->v.i ? "true" : "false") : "true");
            break;
        case 's': case 'S':
            str = j_to_string(a);
            if (J_EXC) return 0;
            if (prec >= 0 && j_string_length(str) > prec)
                str = j_string_from_chars(((StringObj *)str)->chars, prec);
            if (conv == 'S') str = m_java_lang_String__toUpperCase____Ljava_lang_String(str);
            break;
        default:
            iae("Conversion = '%c'", conv);
            return 0;
        }
        (void)alt;
        if (!str) str = j_string_from_utf8(body, -1);
        StringObj *so = (StringObj *)str;
        int pad = width - so->length;
        if (pad > 0 && !left && zero && numeric) {          /* zeros after the sign */
            jint s0 = (so->length && (so->chars[0] == '-' || so->chars[0] == '+' || so->chars[0] == ' ')) ? 1 : 0;
            if (s0) j_cat_C(sb, so->chars[0]);
            for (int z = 0; z < pad; z++) j_cat_C(sb, '0');
            j_cat_str(sb, j_string_from_chars(so->chars + s0, so->length - s0));
            continue;
        }
        if (pad > 0 && !left) for (int z = 0; z < pad; z++) j_cat_C(sb, ' ');
        j_cat_str(sb, str);
        if (pad > 0 && left) for (int z = 0; z < pad; z++) j_cat_C(sb, ' ');
    }
#undef AT
    return j_cat_end(sb);
}

jref m_java_lang_String__format__Ljava_lang_StringaLjava_lang_Object__Ljava_lang_String(jref fmt, jref args) {
    return java_format(fmt, args);
}
jref m_java_lang_String__format__Ljava_util_LocaleLjava_lang_StringaLjava_lang_Object__Ljava_lang_String(jref loc, jref fmt, jref args) {
    (void)loc;
    return java_format(fmt, args);
}
jref m_java_lang_String__formatted__aLjava_lang_Object__Ljava_lang_String(jref this_, jref args) {
    return java_format(this_, args);
}
