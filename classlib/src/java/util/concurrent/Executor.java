/* jvmrecomp classlib -- our own java.util.concurrent.Executor (MIT). */
package java.util.concurrent;

public interface Executor {
    void execute(Runnable command);
}
