/* jvmrecomp classlib -- our own java.lang.management.MemoryMXBean (MIT). */
package java.lang.management;

public interface MemoryMXBean extends PlatformManagedObject {
    MemoryUsage getHeapMemoryUsage();
    MemoryUsage getNonHeapMemoryUsage();
    void gc();
}
