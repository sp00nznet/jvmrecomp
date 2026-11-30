/* jvmrecomp classlib -- our own java.util.zip.CRC32 (MIT): the reflected
 * CRC-32 of ISO 3309 / ITU-T V.42 (polynomial 0xEDB88320), table-driven. */
package java.util.zip;

public class CRC32 implements Checksum {
    private static final int[] T = new int[256];
    static {
        for (int n = 0; n < 256; n++) {
            int c = n;
            for (int k = 0; k < 8; k++) c = (c & 1) != 0 ? 0xEDB88320 ^ (c >>> 1) : c >>> 1;
            T[n] = c;
        }
    }
    private int crc;
    public CRC32() {}
    public void update(int b) { int c = ~crc; c = T[(c ^ b) & 0xff] ^ (c >>> 8); crc = ~c; }
    public void update(byte[] b, int off, int len) {
        if (off < 0 || len < 0 || off > b.length - len) throw new ArrayIndexOutOfBoundsException();
        int c = ~crc;
        for (int i = off, e = off + len; i < e; i++) c = T[(c ^ b[i]) & 0xff] ^ (c >>> 8);
        crc = ~c;
    }
    public void update(byte[] b) { update(b, 0, b.length); }
    public void update(java.nio.ByteBuffer buf) {
        int c = ~crc;
        while (buf.hasRemaining()) c = T[(c ^ buf.get()) & 0xff] ^ (c >>> 8);
        crc = ~c;
    }
    public void reset() { crc = 0; }
    public long getValue() { return crc & 0xffffffffL; }
}
