/* uses classlib -- Regex: the classlib's java.util.regex (Pattern, Matcher). */
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Regex {
    static void show(String re, String in) {
        Matcher m = Pattern.compile(re).matcher(in);
        StringBuilder sb = new StringBuilder(re + " | " + in + " :");
        while (m.find()) {
            sb.append(" [").append(m.group()).append('@').append(m.start());
            for (int i = 1; i <= m.groupCount(); i++) sb.append(' ').append(i).append('=').append(m.group(i));
            sb.append(']');
        }
        System.out.println(sb);
    }
    public static void main(String[] args) {
        show("(\\w+)@(\\w+)\\.com", "a@b.com, joe@zomboid.com x@y.org");
        show("a*?b", "aaab ab b");
        show("(a|ab)(c|bcd)(d*)", "abcd");
        show("\\b\\d{2,3}\\b", "1 22 333 4444");
        show("(?i)hello", "Hello HELLO hello");
        show("^\\s*(\\w+)\\s*=\\s*(.*?)\\s*$", "  key = some value  ");
        show("(\\d+)-(\\1)", "12-12 3-4 7-7");
        show("[a-z&&[^aeiou]]+", "programming");
        show("x(?=y)", "xy xz");
        show("(?<!\\$)\\b\\d+", "$12 34");
        show("(?<year>\\d{4})-(?<mon>\\d\\d)", "on 2026-11 and 1999-01");
        show("", "ab");
        show("[^,]+", "a,b,,c");
        show("(?m)^\\w+$", "one\ntwo\nthree");
        show("a.c", "abc a\nc");
        show("(?s)a.c", "a\nc");
        show("\\Q.*\\E+", ".*.*x");
        Matcher m = Pattern.compile("(?<year>\\d{4})").matcher("year 2026");
        System.out.println(m.find() + " " + m.group("year") + " " + m.start("year") + " " + m.end());
        System.out.println(Pattern.compile("(\\w)(\\d)").matcher("a1 b2 c").replaceAll("$2$1"));
        System.out.println(Pattern.compile("o").matcher("foo boo").replaceFirst("0"));
        Matcher r = Pattern.compile("cat").matcher("one cat two cats in the yard");
        StringBuffer sb = new StringBuffer();
        while (r.find()) r.appendReplacement(sb, "dog\\$");
        r.appendTail(sb);
        System.out.println(sb);
        Matcher reg = Pattern.compile("\\d+").matcher("abc 123 def 456");
        reg.region(8, 15);
        System.out.println(reg.find() + " " + reg.group() + " " + reg.regionStart() + " " + reg.lookingAt() + " " + reg.matches());
        System.out.println(Pattern.matches("[0-9a-f]+", "deadbeef") + " " + Pattern.matches("[0-9a-f]+", "xyz"));
        System.out.println(String.join("|", Pattern.compile("\\s*,\\s*").split("a , b,c ,, d")));
        System.out.println(Pattern.compile(Pattern.quote("1+1=2")).matcher("is 1+1=2?").find());
        System.out.println(Matcher.quoteReplacement("$5\\x"));
        try { Pattern.compile("(unclosed"); } catch (java.util.regex.PatternSyntaxException e) { System.out.println("syntax: " + e.getDescription()); }
        Matcher none = Pattern.compile("z").matcher("abc");
        try { none.group(); } catch (IllegalStateException e) { System.out.println("no match: " + e.getMessage()); }
        System.out.println(Pattern.compile("(a)?b").matcher("b").matches() + " " + Pattern.compile("(a)?(b)").matcher("b").replaceAll("[$1|$2]"));
    }
}
