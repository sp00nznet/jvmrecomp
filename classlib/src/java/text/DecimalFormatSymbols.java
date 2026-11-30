/* jvmrecomp classlib -- our own java.text.DecimalFormatSymbols (MIT): US symbols only. */
package java.text;

import java.util.Locale;

public class DecimalFormatSymbols {
    public DecimalFormatSymbols() {}
    public DecimalFormatSymbols(Locale l) {}
    public static DecimalFormatSymbols getInstance() { return new DecimalFormatSymbols(); }
    public static DecimalFormatSymbols getInstance(Locale l) { return new DecimalFormatSymbols(); }
    public char getDecimalSeparator() { return '.'; }
    public char getGroupingSeparator() { return ','; }
    public void setDecimalSeparator(char c) {}
    public void setGroupingSeparator(char c) {}
}
