/* jvmrecomp classlib -- our own java.util.concurrent.CopyOnWriteArraySet (MIT): a LinkedHashSet under its monitor */
package java.util.concurrent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;

public class CopyOnWriteArraySet<E> extends LinkedHashSet<E> {
    public CopyOnWriteArraySet() { super(); }
    public synchronized boolean add(E e) { return super.add(e); }
    public synchronized boolean remove(Object o) { return super.remove(o); }
    public synchronized boolean contains(Object o) { return super.contains(o); }
    public synchronized int size() { return super.size(); }
    public synchronized void clear() { super.clear(); }
    public synchronized Iterator<E> iterator() {
        ArrayList<E> l = new ArrayList<>();
        for (Iterator<E> it = super.iterator(); it.hasNext(); ) l.add(it.next());
        return l.iterator();
    }
}
