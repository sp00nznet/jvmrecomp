/* jvmrecomp classlib -- our own java.util.concurrent.locks.ReadWriteLock (MIT). */
package java.util.concurrent.locks;

public interface ReadWriteLock {
    Lock readLock();
    Lock writeLock();
}
