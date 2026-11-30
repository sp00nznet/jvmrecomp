/* jvmrecomp classlib -- our own java.util.concurrent.RejectedExecutionHandler (MIT). */
package java.util.concurrent;

public interface RejectedExecutionHandler {
    void rejectedExecution(Runnable r, ThreadPoolExecutor executor);
}
