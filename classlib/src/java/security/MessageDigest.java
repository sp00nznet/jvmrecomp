/* jvmrecomp classlib -- our own java.security.MessageDigest (MIT): MD5,
 * SHA-1 and SHA-256, written from their specifications (RFC 1321,
 * FIPS 180-4). ponytail: no other algorithms, no providers. */
package java.security;

public abstract class MessageDigest implements Cloneable {
    private final String algorithm;
    private byte[] buf = new byte[64];
    private int bufLen;
    private long total;

    protected MessageDigest(String algorithm) { this.algorithm = algorithm; }

    public static MessageDigest getInstance(String alg) throws NoSuchAlgorithmException {
        switch (alg.toUpperCase()) {
            case "MD5": return new Md5();
            case "SHA-1": case "SHA1": case "SHA": return new Sha1();
            case "SHA-256": case "SHA256": return new Sha256();
            default: throw new NoSuchAlgorithmException(alg + " MessageDigest not available");
        }
    }
    public final String getAlgorithm() { return algorithm; }
    public abstract int getDigestLength();

    public void update(byte b) { buf[bufLen++] = b; total++; if (bufLen == 64) { block(buf, 0); bufLen = 0; } }
    public void update(byte[] b) { update(b, 0, b.length); }
    public void update(byte[] b, int off, int len) {
        for (int i = 0; i < len; i++) update(b[off + i]);
    }
    public byte[] digest(byte[] b) { update(b); return digest(); }
    public byte[] digest() {
        long bits = total * 8;
        update((byte) 0x80);
        while (bufLen != 56) update((byte) 0);
        for (int i = 0; i < 8; i++) update((byte) (bigEndian() ? bits >>> (56 - 8 * i) : bits >>> (8 * i)));
        byte[] out = result();
        reset();
        return out;
    }
    public void reset() { bufLen = 0; total = 0; init(); }
    public Object clone() throws CloneNotSupportedException {
        MessageDigest m;
        try { m = getInstance(algorithm); } catch (NoSuchAlgorithmException e) { throw new CloneNotSupportedException(); }
        m.buf = buf.clone(); m.bufLen = bufLen; m.total = total;
        m.copyState(this);
        return m;
    }

    abstract boolean bigEndian();
    abstract void init();
    abstract void block(byte[] b, int off);
    abstract byte[] result();
    abstract void copyState(MessageDigest from);

    static int be32(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | (b[o + 3] & 255); }
    static int le32(byte[] b, int o) { return (b[o] & 255) | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | (b[o + 3] & 255) << 24; }

    static final class Md5 extends MessageDigest {
        private static final int[] S = { 7, 12, 17, 22, 5, 9, 14, 20, 4, 11, 16, 23, 6, 10, 15, 21 };
        private static final int[] K = new int[64];
        static { for (int i = 0; i < 64; i++) K[i] = (int) (long) Math.floor(Math.abs(Math.sin(i + 1)) * 4294967296.0); }
        private int a, b, c, d;
        Md5() { super("MD5"); init(); }
        public int getDigestLength() { return 16; }
        boolean bigEndian() { return false; }
        void init() { a = 0x67452301; b = 0xefcdab89; c = 0x98badcfe; d = 0x10325476; }
        void block(byte[] x, int off) {
            int[] m = new int[16];
            for (int i = 0; i < 16; i++) m[i] = le32(x, off + 4 * i);
            int A = a, B = b, C = c, D = d;
            for (int i = 0; i < 64; i++) {
                int f, g;
                if (i < 16) { f = (B & C) | (~B & D); g = i; }
                else if (i < 32) { f = (D & B) | (~D & C); g = (5 * i + 1) & 15; }
                else if (i < 48) { f = B ^ C ^ D; g = (3 * i + 5) & 15; }
                else { f = C ^ (B | ~D); g = (7 * i) & 15; }
                int t = D; D = C; C = B;
                B = B + Integer.rotateLeft(A + f + K[i] + m[g], S[(i >> 4) * 4 + (i & 3)]);
                A = t;
            }
            a += A; b += B; c += C; d += D;
        }
        byte[] result() {
            byte[] o = new byte[16];
            int[] h = { a, b, c, d };
            for (int i = 0; i < 16; i++) o[i] = (byte) (h[i >> 2] >>> (8 * (i & 3)));
            return o;
        }
        void copyState(MessageDigest f) { Md5 m = (Md5) f; a = m.a; b = m.b; c = m.c; d = m.d; }
    }

    static final class Sha1 extends MessageDigest {
        private int h0, h1, h2, h3, h4;
        Sha1() { super("SHA-1"); init(); }
        public int getDigestLength() { return 20; }
        boolean bigEndian() { return true; }
        void init() { h0 = 0x67452301; h1 = 0xEFCDAB89; h2 = 0x98BADCFE; h3 = 0x10325476; h4 = 0xC3D2E1F0; }
        void block(byte[] x, int off) {
            int[] w = new int[80];
            for (int i = 0; i < 16; i++) w[i] = be32(x, off + 4 * i);
            for (int i = 16; i < 80; i++) w[i] = Integer.rotateLeft(w[i - 3] ^ w[i - 8] ^ w[i - 14] ^ w[i - 16], 1);
            int A = h0, B = h1, C = h2, D = h3, E = h4;
            for (int i = 0; i < 80; i++) {
                int f, k;
                if (i < 20) { f = (B & C) | (~B & D); k = 0x5A827999; }
                else if (i < 40) { f = B ^ C ^ D; k = 0x6ED9EBA1; }
                else if (i < 60) { f = (B & C) | (B & D) | (C & D); k = 0x8F1BBCDC; }
                else { f = B ^ C ^ D; k = 0xCA62C1D6; }
                int t = Integer.rotateLeft(A, 5) + f + E + k + w[i];
                E = D; D = C; C = Integer.rotateLeft(B, 30); B = A; A = t;
            }
            h0 += A; h1 += B; h2 += C; h3 += D; h4 += E;
        }
        byte[] result() {
            int[] h = { h0, h1, h2, h3, h4 };
            byte[] o = new byte[20];
            for (int i = 0; i < 20; i++) o[i] = (byte) (h[i >> 2] >>> (24 - 8 * (i & 3)));
            return o;
        }
        void copyState(MessageDigest f) { Sha1 m = (Sha1) f; h0 = m.h0; h1 = m.h1; h2 = m.h2; h3 = m.h3; h4 = m.h4; }
    }

    static final class Sha256 extends MessageDigest {
        private static final int[] K = {
            0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
            0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
            0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
            0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
            0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
            0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
            0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
            0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2 };
        private final int[] h = new int[8];
        Sha256() { super("SHA-256"); init(); }
        public int getDigestLength() { return 32; }
        boolean bigEndian() { return true; }
        void init() {
            int[] iv = { 0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a, 0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19 };
            System.arraycopy(iv, 0, h, 0, 8);
        }
        void block(byte[] x, int off) {
            int[] w = new int[64];
            for (int i = 0; i < 16; i++) w[i] = be32(x, off + 4 * i);
            for (int i = 16; i < 64; i++) {
                int s0 = Integer.rotateRight(w[i - 15], 7) ^ Integer.rotateRight(w[i - 15], 18) ^ (w[i - 15] >>> 3);
                int s1 = Integer.rotateRight(w[i - 2], 17) ^ Integer.rotateRight(w[i - 2], 19) ^ (w[i - 2] >>> 10);
                w[i] = w[i - 16] + s0 + w[i - 7] + s1;
            }
            int A = h[0], B = h[1], C = h[2], D = h[3], E = h[4], F = h[5], G = h[6], H = h[7];
            for (int i = 0; i < 64; i++) {
                int S1 = Integer.rotateRight(E, 6) ^ Integer.rotateRight(E, 11) ^ Integer.rotateRight(E, 25);
                int t1 = H + S1 + ((E & F) ^ (~E & G)) + K[i] + w[i];
                int S0 = Integer.rotateRight(A, 2) ^ Integer.rotateRight(A, 13) ^ Integer.rotateRight(A, 22);
                int t2 = S0 + ((A & B) ^ (A & C) ^ (B & C));
                H = G; G = F; F = E; E = D + t1; D = C; C = B; B = A; A = t1 + t2;
            }
            h[0] += A; h[1] += B; h[2] += C; h[3] += D; h[4] += E; h[5] += F; h[6] += G; h[7] += H;
        }
        byte[] result() {
            byte[] o = new byte[32];
            for (int i = 0; i < 32; i++) o[i] = (byte) (h[i >> 2] >>> (24 - 8 * (i & 3)));
            return o;
        }
        void copyState(MessageDigest f) { System.arraycopy(((Sha256) f).h, 0, h, 0, 8); }
    }
}
