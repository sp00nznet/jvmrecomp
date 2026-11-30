/* jvmrecomp classlib -- our own java.util.LinkedHashSet (MIT). */
package java.util;

public class LinkedHashSet<E> extends HashSet<E> {
    public LinkedHashSet() { super(new LinkedHashMap<>()); }
    public LinkedHashSet(int initialCapacity) { super(new LinkedHashMap<>(initialCapacity)); }
    public LinkedHashSet(Collection<? extends E> c) { super(new LinkedHashMap<>()); addAll(c); }
}
