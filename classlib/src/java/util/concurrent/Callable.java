/* jvmrecomp classlib -- our own java.util.concurrent.Callable (MIT). */
package java.util.concurrent;

@FunctionalInterface
public interface Callable<V> {
    V call() throws Exception;
}
