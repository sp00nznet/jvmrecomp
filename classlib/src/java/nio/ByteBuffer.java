/* jvmrecomp classlib -- our own java.nio.ByteBuffer (MIT). Heap and
 * "direct" buffers are both a byte[] (the collector never moves objects, so
 * a direct buffer's address is the array's data plus `offset`; the JNI layer
 * reads `hb` and `offset`). */
package java.nio;

public class ByteBuffer extends Buffer implements Comparable<ByteBuffer> {
    final byte[] hb;
    final int offset;
    final boolean direct, readOnly;
    boolean bigEndian = true;

    ByteBuffer(byte[] hb, int offset, int mark, int pos, int lim, int cap, boolean direct, boolean readOnly) {
        super(mark, pos, lim, cap);
        this.hb = hb; this.offset = offset; this.direct = direct; this.readOnly = readOnly;
    }
    public static ByteBuffer allocate(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new ByteBuffer(new byte[n], 0, -1, 0, n, n, false, false);
    }
    public static ByteBuffer allocateDirect(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new ByteBuffer(new byte[n], 0, -1, 0, n, n, true, false);
    }
    public static ByteBuffer wrap(byte[] a, int off, int len) {
        if (off < 0 || len < 0 || off + len > a.length) throw new IndexOutOfBoundsException();
        return new ByteBuffer(a, 0, -1, off, off + len, a.length, false, false);
    }
    public static ByteBuffer wrap(byte[] a) { return wrap(a, 0, a.length); }

    final int ix(int i) { return offset + i; }
    final void ro() { if (readOnly) throw new ReadOnlyBufferException(); }
    final long load(int at, int n) {
        long v = 0;
        if (bigEndian) for (int i = 0; i < n; i++) v = (v << 8) | (hb[at + i] & 0xff);
        else for (int i = n - 1; i >= 0; i--) v = (v << 8) | (hb[at + i] & 0xff);
        return v;
    }
    final void store(int at, int n, long v) {
        if (bigEndian) for (int i = n - 1; i >= 0; i--) { hb[at + i] = (byte) v; v >>= 8; }
        else for (int i = 0; i < n; i++) { hb[at + i] = (byte) v; v >>= 8; }
    }

    public final ByteOrder order() { return bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN; }
    public final ByteBuffer order(ByteOrder o) { bigEndian = o == ByteOrder.BIG_ENDIAN; return this; }

    public byte get() { return hb[ix(nextGet())]; }
    public byte get(int i) { return hb[ix(check(i))]; }
    public ByteBuffer put(byte b) { ro(); hb[ix(nextPut())] = b; return this; }
    public ByteBuffer put(int i, byte b) { ro(); hb[ix(check(i))] = b; return this; }
    public ByteBuffer get(byte[] dst, int off, int len) {
        if (off < 0 || len < 0 || off + len > dst.length) throw new IndexOutOfBoundsException();
        int p = nextGet(len);
        System.arraycopy(hb, ix(p), dst, off, len);
        return this;
    }
    public ByteBuffer get(byte[] dst) { return get(dst, 0, dst.length); }
    public ByteBuffer get(int i, byte[] dst, int off, int len) {
        check(i, len);
        System.arraycopy(hb, ix(i), dst, off, len);
        return this;
    }
    public ByteBuffer get(int i, byte[] dst) { return get(i, dst, 0, dst.length); }
    public ByteBuffer put(byte[] src, int off, int len) {
        ro();
        if (off < 0 || len < 0 || off + len > src.length) throw new IndexOutOfBoundsException();
        int p = nextPut(len);
        System.arraycopy(src, off, hb, ix(p), len);
        return this;
    }
    public final ByteBuffer put(byte[] src) { return put(src, 0, src.length); }
    public ByteBuffer put(int i, byte[] src, int off, int len) {
        ro();
        check(i, len);
        System.arraycopy(src, off, hb, ix(i), len);
        return this;
    }
    public ByteBuffer put(ByteBuffer src) {
        if (src == this) throw new IllegalArgumentException("The source buffer is this buffer");
        ro();
        int n = src.remaining();
        int p = nextPut(n);
        int s = src.nextGet(n);
        System.arraycopy(src.hb, src.ix(s), hb, ix(p), n);
        return this;
    }
    public ByteBuffer put(int i, ByteBuffer src, int off, int len) {
        ro();
        check(i, len);
        src.check(off, len);
        System.arraycopy(src.hb, src.ix(off), hb, ix(i), len);
        return this;
    }

    public char getChar() { long b = load(ix(nextGet(2)), 2); return (char) b; }
    public char getChar(int i) { long b = load(ix(check(i, 2)), 2); return (char) b; }
    public ByteBuffer putChar(char v) { ro(); store(ix(nextPut(2)), 2, (long) v); return this; }
    public ByteBuffer putChar(int i, char v) { ro(); store(ix(check(i, 2)), 2, (long) v); return this; }
    public CharBuffer asCharBuffer() {
        int n = remaining() / 2;
        return new CharBuffer(this, ix(position), bigEndian, readOnly, n);
    }
    public short getShort() { long b = load(ix(nextGet(2)), 2); return (short) b; }
    public short getShort(int i) { long b = load(ix(check(i, 2)), 2); return (short) b; }
    public ByteBuffer putShort(short v) { ro(); store(ix(nextPut(2)), 2, (long) v); return this; }
    public ByteBuffer putShort(int i, short v) { ro(); store(ix(check(i, 2)), 2, (long) v); return this; }
    public ShortBuffer asShortBuffer() {
        int n = remaining() / 2;
        return new ShortBuffer(this, ix(position), bigEndian, readOnly, n);
    }
    public int getInt() { long b = load(ix(nextGet(4)), 4); return (int) b; }
    public int getInt(int i) { long b = load(ix(check(i, 4)), 4); return (int) b; }
    public ByteBuffer putInt(int v) { ro(); store(ix(nextPut(4)), 4, (long) v); return this; }
    public ByteBuffer putInt(int i, int v) { ro(); store(ix(check(i, 4)), 4, (long) v); return this; }
    public IntBuffer asIntBuffer() {
        int n = remaining() / 4;
        return new IntBuffer(this, ix(position), bigEndian, readOnly, n);
    }
    public long getLong() { long b = load(ix(nextGet(8)), 8); return b; }
    public long getLong(int i) { long b = load(ix(check(i, 8)), 8); return b; }
    public ByteBuffer putLong(long v) { ro(); store(ix(nextPut(8)), 8, v); return this; }
    public ByteBuffer putLong(int i, long v) { ro(); store(ix(check(i, 8)), 8, v); return this; }
    public LongBuffer asLongBuffer() {
        int n = remaining() / 8;
        return new LongBuffer(this, ix(position), bigEndian, readOnly, n);
    }
    public float getFloat() { long b = load(ix(nextGet(4)), 4); return Float.intBitsToFloat((int) b); }
    public float getFloat(int i) { long b = load(ix(check(i, 4)), 4); return Float.intBitsToFloat((int) b); }
    public ByteBuffer putFloat(float v) { ro(); store(ix(nextPut(4)), 4, (long) Float.floatToRawIntBits(v)); return this; }
    public ByteBuffer putFloat(int i, float v) { ro(); store(ix(check(i, 4)), 4, (long) Float.floatToRawIntBits(v)); return this; }
    public FloatBuffer asFloatBuffer() {
        int n = remaining() / 4;
        return new FloatBuffer(this, ix(position), bigEndian, readOnly, n);
    }
    public double getDouble() { long b = load(ix(nextGet(8)), 8); return Double.longBitsToDouble(b); }
    public double getDouble(int i) { long b = load(ix(check(i, 8)), 8); return Double.longBitsToDouble(b); }
    public ByteBuffer putDouble(double v) { ro(); store(ix(nextPut(8)), 8, Double.doubleToRawLongBits(v)); return this; }
    public ByteBuffer putDouble(int i, double v) { ro(); store(ix(check(i, 8)), 8, Double.doubleToRawLongBits(v)); return this; }
    public DoubleBuffer asDoubleBuffer() {
        int n = remaining() / 8;
        return new DoubleBuffer(this, ix(position), bigEndian, readOnly, n);
    }

    public ByteBuffer slice() {
        return new ByteBuffer(hb, ix(position), -1, 0, remaining(), remaining(), direct, readOnly);
    }
    public ByteBuffer slice(int index, int length) {
        check(index, length);
        return new ByteBuffer(hb, ix(index), -1, 0, length, length, direct, readOnly);
    }
    public ByteBuffer duplicate() {
        ByteBuffer b = new ByteBuffer(hb, offset, mark, position, limit, capacity, direct, readOnly);
        b.bigEndian = bigEndian;
        return b;
    }
    public ByteBuffer asReadOnlyBuffer() {
        ByteBuffer b = new ByteBuffer(hb, offset, mark, position, limit, capacity, direct, true);
        b.bigEndian = bigEndian;
        return b;
    }
    public ByteBuffer compact() {
        ro();
        int n = remaining();
        System.arraycopy(hb, ix(position), hb, ix(0), n);
        position = n; limit = capacity; mark = -1;
        return this;
    }
    public final boolean hasArray() { return !readOnly && !direct; }
    public final byte[] array() {
        if (readOnly) throw new ReadOnlyBufferException();
        if (direct) throw new UnsupportedOperationException();
        return hb;
    }
    public final int arrayOffset() {
        if (readOnly) throw new ReadOnlyBufferException();
        if (direct) throw new UnsupportedOperationException();
        return offset;
    }
    public boolean isDirect() { return direct; }
    public boolean isReadOnly() { return readOnly; }

    public ByteBuffer position(int p) { super.position(p); return this; }
    public ByteBuffer limit(int l) { super.limit(l); return this; }
    public ByteBuffer mark() { super.mark(); return this; }
    public ByteBuffer reset() { super.reset(); return this; }
    public ByteBuffer clear() { super.clear(); return this; }
    public ByteBuffer flip() { super.flip(); return this; }
    public ByteBuffer rewind() { super.rewind(); return this; }

    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + get(i);
        return h;
    }
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ByteBuffer b) || remaining() != b.remaining()) return false;
        for (int i = 0; i < remaining(); i++) if (get(position + i) != b.get(b.position + i)) return false;
        return true;
    }
    public int compareTo(ByteBuffer b) {
        int n = Math.min(remaining(), b.remaining());
        for (int i = 0; i < n; i++) {
            int c = Byte.compare(get(position + i), b.get(b.position + i));
            if (c != 0) return c;
        }
        return remaining() - b.remaining();
    }
    public String toString() {
        return (direct ? "java.nio.DirectByteBuffer" : "java.nio.HeapByteBuffer") + "[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
