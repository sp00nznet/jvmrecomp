/* jvmrecomp classlib -- our own java.util.AbstractSet (MIT). */
package java.util;

public abstract class AbstractSet<E> extends AbstractCollection<E> implements Set<E> {
    protected AbstractSet() {}

    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof Set)) return false;
        Collection<?> c = (Collection<?>) o;
        return c.size() == size() && containsAll(c);
    }

    public int hashCode() {
        int h = 0;
        for (E e : this) h += e == null ? 0 : e.hashCode();
        return h;
    }
}
