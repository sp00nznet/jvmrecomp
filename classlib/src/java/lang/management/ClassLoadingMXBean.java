/* jvmrecomp classlib -- our own java.lang.management.ClassLoadingMXBean (MIT). */
package java.lang.management;

public interface ClassLoadingMXBean extends PlatformManagedObject {
    int getLoadedClassCount();
    long getTotalLoadedClassCount();
    long getUnloadedClassCount();
}
