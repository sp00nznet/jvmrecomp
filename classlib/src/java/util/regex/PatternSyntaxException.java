/* jvmrecomp classlib -- our own java.util.regex.PatternSyntaxException (MIT). */
package java.util.regex;

public class PatternSyntaxException extends IllegalArgumentException {
    private final String desc, regex;
    private final int index;
    public PatternSyntaxException(String desc, String regex, int index) {
        super(desc + (index >= 0 ? " near index " + index : "") + "\n" + regex);
        this.desc = desc; this.regex = regex; this.index = index;
    }
    public String getDescription() { return desc; }
    public String getPattern() { return regex; }
    public int getIndex() { return index; }
}
