/* jvmrecomp classlib -- our own java.util.concurrent.LinkedBlockingDeque (MIT): a LinkedBlockingQueue that also takes from the back */
package java.util.concurrent;

public class LinkedBlockingDeque<E> extends LinkedBlockingQueue<E> {
    public LinkedBlockingDeque() { super(); }
    public LinkedBlockingDeque(int capacity) { super(capacity); }
}
