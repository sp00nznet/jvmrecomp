/* jvmrecomp classlib -- our own java.util.concurrent.ThreadFactory (MIT). */
package java.util.concurrent;

public interface ThreadFactory {
    Thread newThread(Runnable r);
}
