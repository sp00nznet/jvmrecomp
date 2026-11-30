/* jvmrecomp classlib -- our own java.util.AbstractCollection (MIT). */
package java.util;

public abstract class AbstractCollection<E> implements Collection<E> {
    protected AbstractCollection() {}

    public abstract Iterator<E> iterator();
    public abstract int size();

    public boolean isEmpty() { return size() == 0; }

    public boolean contains(Object o) {
        for (Iterator<E> it = iterator(); it.hasNext(); ) if (Objects.equals(o, it.next())) return true;
        return false;
    }

    public Object[] toArray() {
        Object[] a = new Object[size()];
        int i = 0;
        for (Iterator<E> it = iterator(); it.hasNext(); ) a[i++] = it.next();
        return a;
    }

    public <T> T[] toArray(T[] a) {
        Object[] src = toArray();
        if (a.length < src.length) a = (T[]) Arrays.copyOf(a, src.length);
        System.arraycopy(src, 0, a, 0, src.length);
        if (a.length > src.length) a[src.length] = null;
        return a;
    }

    public boolean add(E e) { throw new UnsupportedOperationException("add"); }

    public boolean remove(Object o) {
        for (Iterator<E> it = iterator(); it.hasNext(); ) {
            if (Objects.equals(o, it.next())) { it.remove(); return true; }
        }
        return false;
    }

    public boolean containsAll(Collection<?> c) {
        for (Object o : c) if (!contains(o)) return false;
        return true;
    }

    public boolean addAll(Collection<? extends E> c) {
        boolean changed = false;
        for (E e : c) changed |= add(e);
        return changed;
    }

    public boolean removeAll(Collection<?> c) {
        boolean changed = false;
        for (Iterator<E> it = iterator(); it.hasNext(); ) {
            if (c.contains(it.next())) { it.remove(); changed = true; }
        }
        return changed;
    }

    public boolean retainAll(Collection<?> c) {
        boolean changed = false;
        for (Iterator<E> it = iterator(); it.hasNext(); ) {
            if (!c.contains(it.next())) { it.remove(); changed = true; }
        }
        return changed;
    }

    public void clear() {
        for (Iterator<E> it = iterator(); it.hasNext(); ) { it.next(); it.remove(); }
    }

    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (E e : this) {
            if (!first) sb.append(", ");
            first = false;
            sb.append(e == this ? "(this Collection)" : String.valueOf(e));
        }
        return sb.append(']').toString();
    }
}
