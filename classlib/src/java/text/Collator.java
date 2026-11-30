/* jvmrecomp classlib -- our own java.text.Collator (MIT). ponytail: plain
 * UTF-16 order at every strength (no locale rules). */
package java.text;

import java.util.Comparator;
import java.util.Locale;

public class Collator implements Comparator<Object> {
    public static final int PRIMARY = 0, SECONDARY = 1, TERTIARY = 2, IDENTICAL = 3;
    private int strength = TERTIARY;
    protected Collator() {}
    public static Collator getInstance() { return new Collator(); }
    public static Collator getInstance(Locale l) { return new Collator(); }
    public int compare(String a, String b) {
        return strength == PRIMARY ? a.compareToIgnoreCase(b) : a.compareTo(b);
    }
    public int compare(Object a, Object b) { return compare((String) a, (String) b); }
    public void setStrength(int s) { strength = s; }
    public int getStrength() { return strength; }
}
