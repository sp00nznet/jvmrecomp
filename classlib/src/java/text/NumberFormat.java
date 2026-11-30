/* jvmrecomp classlib -- our own java.text.NumberFormat (MIT): the base of
 * DecimalFormat; every instance formats the US way. */
package java.text;

import java.util.Locale;

public abstract class NumberFormat {
    boolean grouping = true;
    int minInt = 1, minFrac = 0, maxFrac = 3;

    public static NumberFormat getInstance() { return new DecimalFormat("#,##0.###"); }
    public static NumberFormat getInstance(Locale l) { return getInstance(); }
    public static NumberFormat getNumberInstance() { return getInstance(); }
    public static NumberFormat getNumberInstance(Locale l) { return getInstance(); }
    public static NumberFormat getIntegerInstance() { DecimalFormat f = new DecimalFormat("#,##0"); return f; }
    public static NumberFormat getPercentInstance() { return new DecimalFormat("#,##0%"); }

    public abstract String format(double v);
    public String format(long v) { return format((double) v); }
    public void setGroupingUsed(boolean g) { grouping = g; }
    public boolean isGroupingUsed() { return grouping; }
    public void setMaximumFractionDigits(int n) { maxFrac = Math.max(0, n); if (minFrac > maxFrac) minFrac = maxFrac; }
    public void setMinimumFractionDigits(int n) { minFrac = Math.max(0, n); if (maxFrac < minFrac) maxFrac = minFrac; }
    public void setMinimumIntegerDigits(int n) { minInt = Math.max(0, n); }
    public int getMaximumFractionDigits() { return maxFrac; }
    public int getMinimumFractionDigits() { return minFrac; }
}
