/* jvmrecomp classlib -- our own java.util.zip.Checksum (MIT). */
package java.util.zip;

public interface Checksum {
    void update(int b);
    void update(byte[] b, int off, int len);
    default void update(byte[] b) { update(b, 0, b.length); }
    long getValue();
    void reset();
}
