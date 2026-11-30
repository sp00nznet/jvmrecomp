/* jvmrecomp classlib -- our own java.nio.LongBuffer (MIT): its own long[]
 * (allocate, wrap) or a view on a ByteBuffer's bytes (asXBuffer). */
package java.nio;

public class LongBuffer extends Buffer implements Comparable<LongBuffer> {
    final long[] ha;              /* own storage, or null for a view */
    final int offset;            /* element index into ha, or byte index into bb */
    final ByteBuffer bb;
    final boolean bigEndian, readOnly;

    LongBuffer(long[] ha, int offset, int mark, int pos, int lim, int cap, boolean readOnly) {
        super(mark, pos, lim, cap);
        this.ha = ha; this.offset = offset; this.bb = null; this.bigEndian = false; this.readOnly = readOnly;
    }
    LongBuffer(ByteBuffer bb, int byteOffset, boolean bigEndian, boolean readOnly, int cap) {
        super(-1, 0, cap, cap);
        this.ha = null; this.offset = byteOffset; this.bb = bb; this.bigEndian = bigEndian; this.readOnly = readOnly;
    }
    private LongBuffer view(int mark, int pos, int lim, int cap, int off, boolean ro) {
        LongBuffer b = ha != null ? new LongBuffer(ha, off, mark, pos, lim, cap, ro)
                               : new LongBuffer(bb, off, bigEndian, ro, cap);
        if (ha == null) { b.limit(lim); b.position(pos); if (mark >= 0) { b.position(mark); b.mark(); b.position(pos); } }
        return b;
    }
    public static LongBuffer allocate(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new LongBuffer(new long[n], 0, -1, 0, n, n, false);
    }
    public static LongBuffer wrap(long[] a, int off, int len) {
        if (off < 0 || len < 0 || off + len > a.length) throw new IndexOutOfBoundsException();
        return new LongBuffer(a, 0, -1, off, off + len, a.length, false);
    }
    public static LongBuffer wrap(long[] a) { return wrap(a, 0, a.length); }

    private long at(int i) {
        if (ha != null) return ha[offset + i];
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        long b = bb.load(offset + i * 8, 8);
        bb.bigEndian = be;
        return b;
    }
    private void set(int i, long v) {
        if (readOnly) throw new ReadOnlyBufferException();
        if (ha != null) { ha[offset + i] = v; return; }
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        bb.store(offset + i * 8, 8, v);
        bb.bigEndian = be;
    }
    public long get() { return at(nextGet()); }
    public long get(int i) { return at(check(i)); }
    public LongBuffer put(long v) { set(nextPut(), v); return this; }
    public LongBuffer put(int i, long v) { set(check(i), v); return this; }
    public LongBuffer get(long[] dst, int off, int len) {
        if (off < 0 || len < 0 || off + len > dst.length) throw new IndexOutOfBoundsException();
        int p = nextGet(len);
        for (int i = 0; i < len; i++) dst[off + i] = at(p + i);
        return this;
    }
    public LongBuffer get(long[] dst) { return get(dst, 0, dst.length); }
    public LongBuffer get(int index, long[] dst) {
        check(index, dst.length);
        for (int i = 0; i < dst.length; i++) dst[i] = at(index + i);
        return this;
    }
    public LongBuffer put(long[] src, int off, int len) {
        if (off < 0 || len < 0 || off + len > src.length) throw new IndexOutOfBoundsException();
        int p = nextPut(len);
        for (int i = 0; i < len; i++) set(p + i, src[off + i]);
        return this;
    }
    public final LongBuffer put(long[] src) { return put(src, 0, src.length); }
    public LongBuffer put(int index, long[] src) {
        check(index, src.length);
        for (int i = 0; i < src.length; i++) set(index + i, src[i]);
        return this;
    }
    public LongBuffer put(LongBuffer src) {
        if (src == this) throw new IllegalArgumentException("The source buffer is this buffer");
        int n = src.remaining();
        int p = nextPut(n);
        for (int i = 0; i < n; i++) set(p + i, src.get());
        return this;
    }
    public LongBuffer slice() {
        int n = remaining();
        return ha != null ? new LongBuffer(ha, offset + position, -1, 0, n, n, readOnly)
                          : new LongBuffer(bb, offset + position * 8, bigEndian, readOnly, n);
    }
    public LongBuffer duplicate() { return view(mark, position, limit, capacity, offset, readOnly); }
    public LongBuffer asReadOnlyBuffer() { return view(mark, position, limit, capacity, offset, true); }
    public LongBuffer compact() {
        int n = remaining();
        for (int i = 0; i < n; i++) set(i, at(position + i));
        position = n; limit = capacity; mark = -1;
        return this;
    }
    public ByteOrder order() { return ha != null ? ByteOrder.nativeOrder() : (bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN); }
    public final boolean hasArray() { return ha != null && !readOnly; }
    public final long[] array() {
        if (ha == null) throw new UnsupportedOperationException();
        if (readOnly) throw new ReadOnlyBufferException();
        return ha;
    }
    public final int arrayOffset() {
        if (ha == null) throw new UnsupportedOperationException();
        return offset;
    }
    public boolean isDirect() { return bb != null && bb.direct; }
    public boolean isReadOnly() { return readOnly; }

    public LongBuffer position(int p) { super.position(p); return this; }
    public LongBuffer limit(int l) { super.limit(l); return this; }
    public LongBuffer mark() { super.mark(); return this; }
    public LongBuffer reset() { super.reset(); return this; }
    public LongBuffer clear() { super.clear(); return this; }
    public LongBuffer flip() { super.flip(); return this; }
    public LongBuffer rewind() { super.rewind(); return this; }

    public int compareTo(LongBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            long a = get(position + i), b = o.get(o.position + i);
            int c = Long.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - o.remaining();
    }
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LongBuffer b) || remaining() != b.remaining()) return false;
        return compareTo(b) == 0;
    }
    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
    public String toString() {
        return "java.nio.LongBuffer[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
