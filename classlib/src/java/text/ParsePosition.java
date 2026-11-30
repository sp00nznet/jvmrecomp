/* jvmrecomp classlib -- our own java.text.ParsePosition (MIT). */
package java.text;

public class ParsePosition {
    private int index, errorIndex = -1;
    public ParsePosition(int index) { this.index = index; }
    public int getIndex() { return index; }
    public void setIndex(int i) { index = i; }
    public int getErrorIndex() { return errorIndex; }
    public void setErrorIndex(int i) { errorIndex = i; }
    public boolean equals(Object o) {
        return o instanceof ParsePosition p && p.index == index && p.errorIndex == errorIndex;
    }
    public int hashCode() { return (errorIndex << 16) | index; }
    public String toString() { return getClass().getName() + "[index=" + index + ",errorIndex=" + errorIndex + "]"; }
}
