/* jvmrecomp classlib -- our own java.lang.management.ThreadMXBean (MIT). */
package java.lang.management;

public interface ThreadMXBean extends PlatformManagedObject {
    int getThreadCount();
    int getPeakThreadCount();
    int getDaemonThreadCount();
    long getTotalStartedThreadCount();
    long[] getAllThreadIds();
    boolean isThreadCpuTimeSupported();
    boolean isCurrentThreadCpuTimeSupported();
    long getCurrentThreadCpuTime();
    long getThreadCpuTime(long id);
}
