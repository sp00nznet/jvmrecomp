/* jvmrecomp classlib -- our own java.util.zip.Adler32 (MIT), RFC 1950's checksum. */
package java.util.zip;

public class Adler32 implements Checksum {
    private int a = 1, b;
    public Adler32() {}
    public void update(int x) { a = (a + (x & 0xff)) % 65521; b = (b + a) % 65521; }
    public void update(byte[] buf, int off, int len) {
        if (off < 0 || len < 0 || off > buf.length - len) throw new ArrayIndexOutOfBoundsException();
        int s1 = a, s2 = b;
        while (len > 0) {
            int n = Math.min(len, 3800);
            len -= n;
            while (n-- > 0) { s1 += buf[off++] & 0xff; s2 += s1; }
            s1 %= 65521;
            s2 %= 65521;
        }
        a = s1; b = s2;
    }
    public void update(byte[] buf) { update(buf, 0, buf.length); }
    public void reset() { a = 1; b = 0; }
    public long getValue() { return ((long) b << 16) | a; }
}
