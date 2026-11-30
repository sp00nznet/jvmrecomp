/* jvmrecomp classlib -- our own java.text.Format (MIT): the base a
 * program's own formats extend (sqlite-jdbc's FastDateFormat). */
package java.text;

public abstract class Format implements java.io.Serializable, Cloneable {
    protected Format() {}
    public final String format(Object obj) { return format(obj, new StringBuffer(), new FieldPosition(0)).toString(); }
    public abstract StringBuffer format(Object obj, StringBuffer toAppendTo, FieldPosition pos);
    public abstract Object parseObject(String source, ParsePosition pos);
    public Object parseObject(String source) throws ParseException {
        ParsePosition pos = new ParsePosition(0);
        Object r = parseObject(source, pos);
        if (pos.getIndex() == 0) throw new ParseException("Format.parseObject(String) failed", pos.getErrorIndex());
        return r;
    }
    public Object clone() {
        try { return super.clone(); } catch (CloneNotSupportedException e) { throw new InternalError(e); }
    }
}
