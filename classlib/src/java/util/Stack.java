/* jvmrecomp classlib -- our own java.util.Stack (MIT).
 * ponytail: an ArrayList, not a Vector (the runtime's Vector is C). */
package java.util;

public class Stack<E> extends ArrayList<E> {
    public Stack() { super(); }
    public E push(E e) { add(e); return e; }
    public E pop() {
        if (isEmpty()) throw new EmptyStackException();
        return remove(size() - 1);
    }
    public E peek() {
        if (isEmpty()) throw new EmptyStackException();
        return get(size() - 1);
    }
    public boolean empty() { return isEmpty(); }
    public int search(Object o) {
        int i = lastIndexOf(o);
        return i >= 0 ? size() - i : -1;
    }
}
