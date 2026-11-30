/* jvmrecomp classlib -- our own java.util.zip.Inflater (MIT): RFC 1951
 * inflate (stored, fixed and dynamic Huffman blocks) in the RFC 1950 zlib
 * wrapper, or raw with nowrap.
 *
 * Input is appended to a buffer; output keeps the last 32 KB as the window.
 * A block is decoded in one go: when the input runs out inside it, the
 * decoder rolls back to the block's start and reports needsInput, and the
 * block is decoded again once more input arrives.
 * ponytail: a large block fed in small pieces is decoded more than once;
 * fine for the 512-byte-to-64 KB reads streams do. No preset dictionaries. */
package java.util.zip;

public class Inflater {
    private static final class NeedInput extends RuntimeException {
        NeedInput() { super(); }
    }
    private static final NeedInput NEED = new NeedInput();

    private final boolean nowrap;
    private byte[] in = new byte[0];
    private int inLen;
    private long bitPos;            /* bits consumed from in[0] */
    private int bitBuf, bitCnt;     /* only valid inside decode() */
    private byte[] out = new byte[65536];
    private int outLen, outRead;    /* out[outRead..outLen) is pending for the caller */
    private int blockStart;         /* where this block's output starts (moves when put compacts) */
    private boolean headerDone, lastBlock, finished, starved, ended;
    private long totalIn, totalOut;
    private final Adler32 adler = new Adler32();

    public Inflater() { this(false); }
    public Inflater(boolean nowrap) { this.nowrap = nowrap; }

    public void setInput(byte[] b, int off, int len) {
        if (off < 0 || len < 0 || off > b.length - len) throw new ArrayIndexOutOfBoundsException();
        compactInput();
        if (inLen + len > in.length) in = java.util.Arrays.copyOf(in, Math.max(inLen + len, in.length * 2));
        System.arraycopy(b, off, in, inLen, len);
        inLen += len;
        starved = false;
    }
    public void setInput(byte[] b) { setInput(b, 0, b.length); }
    public void setInput(java.nio.ByteBuffer bb) {
        byte[] b = new byte[bb.remaining()];
        bb.get(b);
        setInput(b, 0, b.length);
    }
    private void compactInput() {
        int whole = (int) (bitPos >>> 3);
        if (whole > 0) {
            System.arraycopy(in, whole, in, 0, inLen - whole);
            inLen -= whole;
            bitPos -= (long) whole << 3;
        }
    }
    public void setDictionary(byte[] b) { throw new IllegalArgumentException("preset dictionaries are not supported"); }
    public boolean needsDictionary() { return false; }
    public boolean needsInput() { return outLen == outRead && !finished && (starved || bitPos >= ((long) inLen << 3)); }
    public boolean finished() { return finished && outLen == outRead; }
    public int getRemaining() { return Math.max(0, inLen - (int) ((bitPos + 7) >>> 3)); }
    public int getAdler() { return (int) adler.getValue(); }
    public int getTotalIn() { return (int) totalIn; }
    public int getTotalOut() { return (int) totalOut; }
    public long getBytesRead() { return totalIn; }
    public long getBytesWritten() { return totalOut; }
    public void reset() {
        inLen = 0; bitPos = 0; outLen = outRead = 0;
        headerDone = lastBlock = finished = starved = false;
        totalIn = totalOut = 0;
        adler.reset();
    }
    public void end() { ended = true; in = new byte[0]; out = new byte[0]; }

    public int inflate(byte[] b) throws DataFormatException { return inflate(b, 0, b.length); }
    public int inflate(byte[] b, int off, int len) throws DataFormatException {
        if (off < 0 || len < 0 || off > b.length - len) throw new ArrayIndexOutOfBoundsException();
        if (ended) throw new NullPointerException("Inflater has been closed");
        if (outLen == outRead && !finished && !starved) decode();
        int n = Math.min(len, outLen - outRead);
        System.arraycopy(out, outRead, b, off, n);
        outRead += n;
        totalOut += n;
        return n;
    }

    /* ---- the decoder ---- */
    private int bit() {
        long byteIx = bitPos >>> 3;
        if (byteIx >= inLen) throw NEED;
        int v = (in[(int) byteIx] >> (int) (bitPos & 7)) & 1;
        bitPos++;
        return v;
    }
    private int bits(int n) {
        int v = 0;
        for (int i = 0; i < n; i++) v |= bit() << i;
        return v;
    }
    private void put(int b) {
        if (outLen == out.length) {
            /* keep the 32 KB window and what the caller hasn't read */
            int keep = Math.max(0, Math.min(outRead, outLen - 32768));
            if (keep > 0) {
                System.arraycopy(out, keep, out, 0, outLen - keep);
                outLen -= keep;
                outRead -= keep;
                blockStart -= keep;
            }
            if (outLen == out.length) out = java.util.Arrays.copyOf(out, out.length * 2);
        }
        out[outLen++] = (byte) b;
    }

    /* decodes blocks until some output is pending, the stream ends, or the input runs out */
    private void decode() throws DataFormatException {
        while (!finished && outLen == outRead) {
            long startBit = bitPos;
            blockStart = outLen;
            try {
                if (!headerDone) {
                    if (!nowrap) {
                        int cmf = bits(8), flg = bits(8);
                        if ((cmf & 0x0f) != 8 || ((cmf << 8) | flg) % 31 != 0) throw new DataFormatException("incorrect header check");
                        if ((flg & 0x20) != 0) throw new DataFormatException("need dictionary");
                    }
                    headerDone = true;
                } else if (lastBlock) {
                    if (!nowrap) {
                        bitPos = (bitPos + 7) & ~7L;
                        long a = 0;
                        for (int i = 0; i < 4; i++) a = (a << 8) | bits(8);
                        if ((int) a != (int) adler.getValue()) throw new DataFormatException("incorrect data check");
                    } else bitPos = (bitPos + 7) & ~7L;
                    finished = true;
                } else {
                    boolean last = bit() == 1;
                    int type = bits(2);
                    if (type == 0) stored();
                    else if (type == 1) codes(FIXED_LIT, FIXED_DIST);
                    else if (type == 2) dynamic();
                    else throw new DataFormatException("invalid block type");
                    lastBlock = last;     /* only once the whole block is in */
                    adler.update(out, blockStart, outLen - blockStart);
                }
            } catch (NeedInput e) {
                bitPos = startBit;
                outLen = outRead = blockStart;   /* nothing of the block was pending */
                starved = true;
                return;
            }
            totalIn += (bitPos - startBit) >>> 3;
        }
    }

    private void stored() throws DataFormatException {
        bitPos = (bitPos + 7) & ~7L;
        int len = bits(16), nlen = bits(16);
        if ((len ^ 0xffff) != nlen) throw new DataFormatException("invalid stored block lengths");
        if ((bitPos >>> 3) + len > inLen) throw NEED;
        int p = (int) (bitPos >>> 3);
        for (int i = 0; i < len; i++) put(in[p + i] & 0xff);
        bitPos += (long) len << 3;
    }

    /* a canonical Huffman code: counts per length and symbols in order */
    private static final class Huff {
        final short[] count = new short[16], symbol;
        Huff(int[] lengths, int n) {
            symbol = new short[n];
            for (int i = 0; i < n; i++) count[lengths[i]]++;
            count[0] = 0;
            short[] offs = new short[16];
            for (int len = 1; len < 15; len++) offs[len + 1] = (short) (offs[len] + count[len]);
            for (int i = 0; i < n; i++) if (lengths[i] != 0) symbol[offs[lengths[i]]++] = (short) i;
        }
    }
    private int decodeSym(Huff h) throws DataFormatException {
        int code = 0, first = 0, index = 0;
        for (int len = 1; len < 16; len++) {
            code |= bit();
            int count = h.count[len];
            if (code - count < first) return h.symbol[index + (code - first)];
            index += count;
            first += count;
            first <<= 1;
            code <<= 1;
        }
        throw new DataFormatException("invalid Huffman code");
    }

    private static final short[] LBASE = { 3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31,
        35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258 };
    private static final short[] LEXT = { 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0 };
    private static final short[] DBASE = { 1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193,
        257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577 };
    private static final short[] DEXT = { 0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13 };
    private static final Huff FIXED_LIT, FIXED_DIST;
    static {
        int[] l = new int[288];
        for (int i = 0; i < 144; i++) l[i] = 8;
        for (int i = 144; i < 256; i++) l[i] = 9;
        for (int i = 256; i < 280; i++) l[i] = 7;
        for (int i = 280; i < 288; i++) l[i] = 8;
        FIXED_LIT = new Huff(l, 288);
        int[] d = new int[30];
        java.util.Arrays.fill(d, 5);
        FIXED_DIST = new Huff(d, 30);
    }

    private void codes(Huff lit, Huff dist) throws DataFormatException {
        for (;;) {
            int sym = decodeSym(lit);
            if (sym < 256) { put(sym); continue; }
            if (sym == 256) return;
            sym -= 257;
            if (sym >= 29) throw new DataFormatException("invalid literal/length code");
            int len = LBASE[sym] + bits(LEXT[sym]);
            int ds = decodeSym(dist);
            if (ds >= 30) throw new DataFormatException("invalid distance code");
            int d = DBASE[ds] + bits(DEXT[ds]);
            if (d > outLen) throw new DataFormatException("invalid distance too far back");
            for (int i = 0; i < len; i++) put(out[outLen - d] & 0xff);
        }
    }

    private static final byte[] ORDER = { 16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15 };
    private void dynamic() throws DataFormatException {
        int nlen = bits(5) + 257, ndist = bits(5) + 1, ncode = bits(4) + 4;
        if (nlen > 286 || ndist > 30) throw new DataFormatException("too many length or distance symbols");
        int[] lengths = new int[320];
        for (int i = 0; i < ncode; i++) lengths[ORDER[i]] = bits(3);
        Huff lencode = new Huff(lengths, 19);
        int[] ll = new int[nlen + ndist];
        for (int i = 0; i < nlen + ndist; ) {
            int sym = decodeSym(lencode);
            if (sym < 16) { ll[i++] = sym; continue; }
            int len = 0, rep;
            if (sym == 16) {
                if (i == 0) throw new DataFormatException("invalid bit length repeat");
                len = ll[i - 1];
                rep = 3 + bits(2);
            } else if (sym == 17) rep = 3 + bits(3);
            else rep = 11 + bits(7);
            if (i + rep > nlen + ndist) throw new DataFormatException("invalid bit length repeat");
            while (rep-- > 0) ll[i++] = len;
        }
        if (ll[256] == 0) throw new DataFormatException("invalid code -- missing end-of-block");
        int[] litl = new int[nlen], distl = new int[ndist];
        System.arraycopy(ll, 0, litl, 0, nlen);
        System.arraycopy(ll, nlen, distl, 0, ndist);
        codes(new Huff(litl, nlen), new Huff(distl, ndist));
    }
}
