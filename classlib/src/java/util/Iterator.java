/* jvmrecomp classlib -- our own java.util.Iterator (MIT). */
package java.util;

public interface Iterator<E> {
    boolean hasNext();
    E next();

    default void remove() { throw new UnsupportedOperationException("remove"); }
}
