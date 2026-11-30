/* jvmrecomp classlib -- our own java.util.concurrent.ConcurrentLinkedQueue (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent;

import java.util.ArrayDeque;

public class ConcurrentLinkedQueue<E> extends ArrayDeque<E> {
    public ConcurrentLinkedQueue() { super(); }
}
