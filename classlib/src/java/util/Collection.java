/*
 * jvmrecomp classlib -- our own java.util, written for what lifted programs
 * use (MIT, see LICENSE). Compiled with javac --patch-module java.base=..., so
 * these declarations replace the JDK's while compiling the classlib only;
 * lifted programs keep calling the methods they were compiled against, which
 * dispatch here by name and descriptor.
 */
package java.util;

import java.util.function.Predicate;

public interface Collection<E> extends Iterable<E> {
    int size();
    boolean isEmpty();
    boolean contains(Object o);
    Iterator<E> iterator();
    Object[] toArray();
    <T> T[] toArray(T[] a);
    boolean add(E e);
    boolean remove(Object o);
    boolean containsAll(Collection<?> c);
    boolean addAll(Collection<? extends E> c);
    boolean removeAll(Collection<?> c);
    boolean retainAll(Collection<?> c);
    void clear();

    /* eager and list-backed: java.util.stream.StreamImpl */
    default java.util.stream.Stream<E> stream() { return java.util.stream.StreamImpl.of(this); }
    default java.util.stream.Stream<E> parallelStream() { return stream(); }

    default boolean removeIf(Predicate<? super E> filter) {
        boolean removed = false;
        for (Iterator<E> it = iterator(); it.hasNext(); ) {
            if (filter.test(it.next())) { it.remove(); removed = true; }
        }
        return removed;
    }
}
