/* jvmrecomp classlib -- our own java.lang.ThreadLocal (MIT).
 * ponytail: one map per ThreadLocal keyed by Thread, under its monitor;
 * a thread's values stay until remove() (the JDK's go with the thread). */
package java.lang;

import java.util.HashMap;
import java.util.function.Supplier;

public class ThreadLocal<T> {
    private final HashMap<Thread, Object> values = new HashMap<>();

    public ThreadLocal() {}
    protected T initialValue() { return null; }

    public static <S> ThreadLocal<S> withInitial(Supplier<? extends S> supplier) {
        if (supplier == null) throw new NullPointerException();
        return new ThreadLocal<S>() {
            protected S initialValue() { return supplier.get(); }
        };
    }

    @SuppressWarnings("unchecked")
    public T get() {
        Thread t = Thread.currentThread();
        synchronized (values) {
            if (values.containsKey(t)) return (T) values.get(t);
        }
        T v = initialValue();
        synchronized (values) { values.put(t, v); }
        return v;
    }
    public void set(T v) {
        Thread t = Thread.currentThread();
        synchronized (values) { values.put(t, v); }
    }
    public void remove() {
        Thread t = Thread.currentThread();
        synchronized (values) { values.remove(t); }
    }
}
