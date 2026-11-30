/* jvmrecomp classlib -- our own java.util.concurrent.CopyOnWriteArrayList (MIT).
 * ponytail: an ArrayList whose add/get/remove/size hold its monitor;
 * iterators don't snapshot the array the way the JDK's do. */
package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;

public class CopyOnWriteArrayList<E> extends ArrayList<E> {
    public CopyOnWriteArrayList() { super(); }
    public CopyOnWriteArrayList(Collection<? extends E> c) { super(c); }
    public synchronized boolean add(E e) { return super.add(e); }
    public synchronized E get(int i) { return super.get(i); }
    public synchronized int size() { return super.size(); }
    public synchronized E remove(int i) { return super.remove(i); }
    public synchronized boolean remove(Object o) { return super.remove(o); }
    public synchronized void clear() { super.clear(); }
}
