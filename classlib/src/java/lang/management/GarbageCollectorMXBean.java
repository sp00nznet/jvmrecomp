/* jvmrecomp classlib -- our own java.lang.management.GarbageCollectorMXBean (MIT). */
package java.lang.management;

public interface GarbageCollectorMXBean extends PlatformManagedObject {
    String getName();
    long getCollectionCount();
    long getCollectionTime();
}
