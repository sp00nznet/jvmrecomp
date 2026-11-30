/* jvmrecomp classlib -- our own java.util.concurrent.CopyOnWriteArrayList (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;

public class CopyOnWriteArrayList<E> extends ArrayList<E> {
    public CopyOnWriteArrayList() { super(); }
    public CopyOnWriteArrayList(Collection<? extends E> c) { super(c); }
}
