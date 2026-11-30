/* jvmrecomp classlib -- our own java.lang.management.ManagementFactory (MIT). */
package java.lang.management;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* The JVM's management beans, answered from what jvmrecomp knows: heap
 * numbers from Runtime, the processor count, the uptime. ponytail: no
 * thread or class counts (fixed answers), no GC/pool/buffer beans (empty
 * lists), no MBean server. */
public class ManagementFactory {
    private static final long START = System.currentTimeMillis();
    private ManagementFactory() {}

    public static RuntimeMXBean getRuntimeMXBean() {
        return new RuntimeMXBean() {
            public String getName() { return "1@jvmrecomp"; }
            public long getPid() { return 1; }
            public String getVmName() { return "jvmrecomp"; }
            public String getVmVendor() { return "jvmrecomp"; }
            public String getVmVersion() { return "25"; }
            public String getSpecVersion() { return "25"; }
            public long getStartTime() { return START; }
            public long getUptime() { return System.currentTimeMillis() - START; }
            public List<String> getInputArguments() { return new ArrayList<>(); }
            public Map<String, String> getSystemProperties() { return new HashMap<>(); }
        };
    }
    public static MemoryMXBean getMemoryMXBean() {
        return new MemoryMXBean() {
            public MemoryUsage getHeapMemoryUsage() {
                Runtime r = Runtime.getRuntime();
                long total = r.totalMemory();
                return new MemoryUsage(0, total - r.freeMemory(), total, r.maxMemory());
            }
            public MemoryUsage getNonHeapMemoryUsage() { return new MemoryUsage(0, 0, 0, -1); }
            public void gc() { System.gc(); }
        };
    }
    public static ThreadMXBean getThreadMXBean() {
        return new ThreadMXBean() {
            public int getThreadCount() { return 1; }
            public int getPeakThreadCount() { return 1; }
            public int getDaemonThreadCount() { return 0; }
            public long getTotalStartedThreadCount() { return 1; }
            public long[] getAllThreadIds() { return new long[] { Thread.currentThread().getId() }; }
            public boolean isThreadCpuTimeSupported() { return false; }
            public boolean isCurrentThreadCpuTimeSupported() { return false; }
            public long getCurrentThreadCpuTime() { return -1; }
            public long getThreadCpuTime(long id) { return -1; }
        };
    }
    public static OperatingSystemMXBean getOperatingSystemMXBean() {
        return new OperatingSystemMXBean() {
            public String getName() { return System.getProperty("os.name"); }
            public String getArch() { return System.getProperty("os.arch"); }
            public String getVersion() { return ""; }
            public int getAvailableProcessors() { return Runtime.getRuntime().availableProcessors(); }
            public double getSystemLoadAverage() { return -1; }
        };
    }
    public static ClassLoadingMXBean getClassLoadingMXBean() {
        return new ClassLoadingMXBean() {
            public int getLoadedClassCount() { return 0; }
            public long getTotalLoadedClassCount() { return 0; }
            public long getUnloadedClassCount() { return 0; }
        };
    }
    public static CompilationMXBean getCompilationMXBean() {
        return new CompilationMXBean() {
            public String getName() { return "jvmrecomp (ahead of time)"; }
            public boolean isCompilationTimeMonitoringSupported() { return false; }
            public long getTotalCompilationTime() { return 0; }
        };
    }
    public static List<GarbageCollectorMXBean> getGarbageCollectorMXBeans() { return new ArrayList<>(); }
    public static List<MemoryPoolMXBean> getMemoryPoolMXBeans() { return new ArrayList<>(); }
    public static <T extends PlatformManagedObject> List<T> getPlatformMXBeans(Class<T> type) { return new ArrayList<>(); }
}
