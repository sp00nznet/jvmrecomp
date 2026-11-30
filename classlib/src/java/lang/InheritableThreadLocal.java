/* jvmrecomp classlib -- our own java.lang.InheritableThreadLocal (MIT).
 * ponytail: a child thread starts from initialValue(), not its parent's
 * value (childValue is never called). */
package java.lang;

public class InheritableThreadLocal<T> extends ThreadLocal<T> {
    public InheritableThreadLocal() {}
    protected T childValue(T parentValue) { return parentValue; }
}
