/* jvmrecomp classlib -- our own java.util.UUID (MIT). */
package java.util;

public final class UUID implements java.io.Serializable, Comparable<UUID> {
    private final long msb, lsb;
    private static java.security.SecureRandom rng;

    public UUID(long mostSigBits, long leastSigBits) { msb = mostSigBits; lsb = leastSigBits; }

    public static UUID randomUUID() {
        byte[] b = new byte[16];
        synchronized (UUID.class) {
            if (rng == null) rng = new java.security.SecureRandom();
            rng.nextBytes(b);
        }
        b[6] = (byte) ((b[6] & 0x0f) | 0x40);   /* version 4 */
        b[8] = (byte) ((b[8] & 0x3f) | 0x80);   /* IETF variant */
        return fromBytes(b);
    }
    public static UUID nameUUIDFromBytes(byte[] name) {
        byte[] b;
        try { b = java.security.MessageDigest.getInstance("MD5").digest(name); }
        catch (java.security.NoSuchAlgorithmException e) { throw new InternalError("MD5 not supported", e); }
        b[6] = (byte) ((b[6] & 0x0f) | 0x30);   /* version 3 */
        b[8] = (byte) ((b[8] & 0x3f) | 0x80);
        return fromBytes(b);
    }
    private static UUID fromBytes(byte[] b) {
        long m = 0, l = 0;
        for (int i = 0; i < 8; i++) m = (m << 8) | (b[i] & 0xff);
        for (int i = 8; i < 16; i++) l = (l << 8) | (b[i] & 0xff);
        return new UUID(m, l);
    }
    public static UUID fromString(String name) {
        String[] p = name.split("-");
        if (p.length != 5) throw new IllegalArgumentException("Invalid UUID string: " + name);
        long m = Long.parseLong(p[0], 16);
        m = (m << 16) | Long.parseLong(p[1], 16);
        m = (m << 16) | Long.parseLong(p[2], 16);
        long l = Long.parseLong(p[3], 16);
        l = (l << 48) | Long.parseLong(p[4], 16);
        return new UUID(m, l);
    }
    public long getMostSignificantBits() { return msb; }
    public long getLeastSignificantBits() { return lsb; }
    public int version() { return (int) ((msb >> 12) & 0x0f); }
    public int variant() { return (int) ((lsb >>> (64 - (lsb >>> 62))) & (lsb >> 63)); }
    private static String hex(long v, int digits) {
        String s = Long.toHexString(v);
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < digits; i++) sb.append('0');
        return sb.append(s).toString();
    }
    public String toString() {
        return hex(msb >>> 32, 8) + "-" + hex((msb >>> 16) & 0xffff, 4) + "-" + hex(msb & 0xffff, 4) + "-"
             + hex(lsb >>> 48, 4) + "-" + hex(lsb & 0xffffffffffffL, 12);
    }
    public int hashCode() { long h = msb ^ lsb; return (int) (h >> 32) ^ (int) h; }
    public boolean equals(Object o) { return o instanceof UUID u && u.msb == msb && u.lsb == lsb; }
    public int compareTo(UUID o) {
        int c = Long.compare(msb, o.msb);
        return c != 0 ? c : Long.compare(lsb, o.lsb);
    }
}
