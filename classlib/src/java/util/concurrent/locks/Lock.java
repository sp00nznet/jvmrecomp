/* jvmrecomp classlib -- our own java.util.concurrent.locks.Lock (MIT). Single-threaded runtime:
 * atomics and locks are plain fields and no-ops until threads land (M2). */
package java.util.concurrent.locks;

public interface Lock {
    void lock();
    void unlock();
    boolean tryLock();
}
