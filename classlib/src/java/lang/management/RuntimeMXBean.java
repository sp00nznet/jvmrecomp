/* jvmrecomp classlib -- our own java.lang.management.RuntimeMXBean (MIT). */
package java.lang.management;

import java.util.List;
import java.util.Map;

public interface RuntimeMXBean extends PlatformManagedObject {
    String getName();
    long getPid();
    String getVmName();
    String getVmVendor();
    String getVmVersion();
    String getSpecVersion();
    long getStartTime();
    long getUptime();
    List<String> getInputArguments();
    Map<String, String> getSystemProperties();
}
