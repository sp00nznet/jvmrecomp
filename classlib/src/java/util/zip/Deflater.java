/* jvmrecomp classlib -- our own java.util.zip.Deflater (MIT): valid RFC 1951
 * output (in the RFC 1950 zlib wrapper unless nowrap) made of stored blocks.
 * ponytail: no compression; every level stores. Input is taken in at
 * setInput (needsInput is true again at once) and leaves in 64 KB blocks,
 * the last at finish(); a real LZ77+Huffman encoder can replace deflate()
 * without changing the interface. */
package java.util.zip;

public class Deflater {
    public static final int DEFLATED = 8, NO_COMPRESSION = 0, BEST_SPEED = 1, BEST_COMPRESSION = 9,
        DEFAULT_COMPRESSION = -1, FILTERED = 1, HUFFMAN_ONLY = 2, DEFAULT_STRATEGY = 0,
        NO_FLUSH = 0, SYNC_FLUSH = 2, FULL_FLUSH = 3;
    private static final int BLOCK = 65535;

    private final boolean nowrap;
    private int level;
    private byte[] pend = new byte[0];      /* input not yet put in a block */
    private int pendLen;
    private byte[] outq = new byte[0];      /* encoded bytes not yet handed out */
    private int outqPos, outqLen;
    private boolean headerDone, finishCalled, trailerDone, ended;
    private long totalIn, totalOut;
    private final Adler32 adler = new Adler32();

    public Deflater() { this(DEFAULT_COMPRESSION, false); }
    public Deflater(int level) { this(level, false); }
    public Deflater(int level, boolean nowrap) {
        if ((level < 0 || level > 9) && level != DEFAULT_COMPRESSION) throw new IllegalArgumentException("invalid compression level");
        this.level = level;
        this.nowrap = nowrap;
    }
    public void setLevel(int level) {
        if ((level < 0 || level > 9) && level != DEFAULT_COMPRESSION) throw new IllegalArgumentException("invalid compression level");
        this.level = level;
    }
    public void setStrategy(int s) {}
    public void setDictionary(byte[] b) { throw new UnsupportedOperationException("preset dictionaries"); }

    public void setInput(byte[] b, int off, int len) {
        if (off < 0 || len < 0 || off > b.length - len) throw new ArrayIndexOutOfBoundsException();
        if (pendLen + len > pend.length) pend = java.util.Arrays.copyOf(pend, Math.max(pendLen + len, pend.length * 2));
        System.arraycopy(b, off, pend, pendLen, len);
        pendLen += len;
        totalIn += len;
        adler.update(b, off, len);
    }
    public void setInput(byte[] b) { setInput(b, 0, b.length); }
    public void setInput(java.nio.ByteBuffer bb) {
        byte[] b = new byte[bb.remaining()];
        bb.get(b);
        setInput(b, 0, b.length);
    }
    public boolean needsInput() { return !finishCalled && outqPos == outqLen && pendLen < BLOCK; }
    public void finish() { finishCalled = true; }
    public boolean finished() { return trailerDone && outqPos == outqLen; }

    private void emit(int b) {
        if (outqLen == outq.length) outq = java.util.Arrays.copyOf(outq, Math.max(64, outq.length * 2));
        outq[outqLen++] = (byte) b;
    }
    /* encodes what can be encoded now into outq */
    private void produce(boolean flush) {
        if (outqPos == outqLen) { outqPos = outqLen = 0; }
        if (!headerDone) {
            if (!nowrap) { emit(0x78); emit(0x01); }
            headerDone = true;
        }
        int off = 0;
        while (pendLen - off >= BLOCK || ((finishCalled || flush) && pendLen - off > 0)) {
            int n = Math.min(BLOCK, pendLen - off);
            boolean last = finishCalled && pendLen - off == n;
            emit(last ? 1 : 0);
            emit(n & 0xff); emit(n >>> 8);
            emit(~n & 0xff); emit((~n >>> 8) & 0xff);
            for (int i = 0; i < n; i++) emit(pend[off + i]);
            off += n;
            if (last) lastSent = true;
        }
        if (off > 0) { System.arraycopy(pend, off, pend, 0, pendLen - off); pendLen -= off; }
        if (finishCalled && !trailerDone) {
            if (!lastSent) { emit(1); emit(0); emit(0); emit(0xff); emit(0xff); lastSent = true; }
            if (!nowrap) {
                int a = (int) adler.getValue();
                emit(a >>> 24); emit((a >>> 16) & 0xff); emit((a >>> 8) & 0xff); emit(a & 0xff);
            }
            trailerDone = true;
        }
    }
    private boolean lastSent;

    public int deflate(byte[] b, int off, int len) { return deflate(b, off, len, NO_FLUSH); }
    public int deflate(byte[] b) { return deflate(b, 0, b.length, NO_FLUSH); }
    public int deflate(byte[] b, int off, int len, int flush) {
        if (off < 0 || len < 0 || off > b.length - len) throw new ArrayIndexOutOfBoundsException();
        if (ended) throw new NullPointerException("Deflater has been closed");
        if (outqPos == outqLen) produce(flush != NO_FLUSH);
        int n = Math.min(len, outqLen - outqPos);
        System.arraycopy(outq, outqPos, b, off, n);
        outqPos += n;
        totalOut += n;
        return n;
    }
    public int getAdler() { return (int) adler.getValue(); }
    public int getTotalIn() { return (int) totalIn; }
    public int getTotalOut() { return (int) totalOut; }
    public long getBytesRead() { return totalIn; }
    public long getBytesWritten() { return totalOut; }
    public void reset() {
        pendLen = 0; outqPos = outqLen = 0;
        headerDone = finishCalled = trailerDone = lastSent = false;
        totalIn = totalOut = 0;
        adler.reset();
    }
    public void end() { ended = true; pend = new byte[0]; outq = new byte[0]; }
}
