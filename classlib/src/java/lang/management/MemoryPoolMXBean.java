/* jvmrecomp classlib -- our own java.lang.management.MemoryPoolMXBean (MIT). */
package java.lang.management;

public interface MemoryPoolMXBean extends PlatformManagedObject {
    String getName();
    MemoryUsage getUsage();
}
