/* jvmrecomp classlib -- our own java.nio.ShortBuffer (MIT): its own short[]
 * (allocate, wrap) or a view on a ByteBuffer's bytes (asXBuffer). */
package java.nio;

public class ShortBuffer extends Buffer implements Comparable<ShortBuffer> {
    final short[] ha;              /* own storage, or null for a view */
    final int offset;            /* element index into ha, or byte index into bb */
    final ByteBuffer bb;
    final boolean bigEndian, readOnly;

    ShortBuffer(short[] ha, int offset, int mark, int pos, int lim, int cap, boolean readOnly) {
        super(mark, pos, lim, cap);
        this.ha = ha; this.offset = offset; this.bb = null; this.bigEndian = false; this.readOnly = readOnly;
    }
    ShortBuffer(ByteBuffer bb, int byteOffset, boolean bigEndian, boolean readOnly, int cap) {
        super(-1, 0, cap, cap);
        this.ha = null; this.offset = byteOffset; this.bb = bb; this.bigEndian = bigEndian; this.readOnly = readOnly;
    }
    private ShortBuffer view(int mark, int pos, int lim, int cap, int off, boolean ro) {
        ShortBuffer b = ha != null ? new ShortBuffer(ha, off, mark, pos, lim, cap, ro)
                               : new ShortBuffer(bb, off, bigEndian, ro, cap);
        if (ha == null) { b.limit(lim); b.position(pos); if (mark >= 0) { b.position(mark); b.mark(); b.position(pos); } }
        return b;
    }
    public static ShortBuffer allocate(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new ShortBuffer(new short[n], 0, -1, 0, n, n, false);
    }
    public static ShortBuffer wrap(short[] a, int off, int len) {
        if (off < 0 || len < 0 || off + len > a.length) throw new IndexOutOfBoundsException();
        return new ShortBuffer(a, 0, -1, off, off + len, a.length, false);
    }
    public static ShortBuffer wrap(short[] a) { return wrap(a, 0, a.length); }

    private short at(int i) {
        if (ha != null) return ha[offset + i];
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        long b = bb.load(offset + i * 2, 2);
        bb.bigEndian = be;
        return (short) b;
    }
    private void set(int i, short v) {
        if (readOnly) throw new ReadOnlyBufferException();
        if (ha != null) { ha[offset + i] = v; return; }
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        bb.store(offset + i * 2, 2, (long) v);
        bb.bigEndian = be;
    }
    public short get() { return at(nextGet()); }
    public short get(int i) { return at(check(i)); }
    public ShortBuffer put(short v) { set(nextPut(), v); return this; }
    public ShortBuffer put(int i, short v) { set(check(i), v); return this; }
    public ShortBuffer get(short[] dst, int off, int len) {
        if (off < 0 || len < 0 || off + len > dst.length) throw new IndexOutOfBoundsException();
        int p = nextGet(len);
        for (int i = 0; i < len; i++) dst[off + i] = at(p + i);
        return this;
    }
    public ShortBuffer get(short[] dst) { return get(dst, 0, dst.length); }
    public ShortBuffer get(int index, short[] dst) {
        check(index, dst.length);
        for (int i = 0; i < dst.length; i++) dst[i] = at(index + i);
        return this;
    }
    public ShortBuffer put(short[] src, int off, int len) {
        if (off < 0 || len < 0 || off + len > src.length) throw new IndexOutOfBoundsException();
        int p = nextPut(len);
        for (int i = 0; i < len; i++) set(p + i, src[off + i]);
        return this;
    }
    public final ShortBuffer put(short[] src) { return put(src, 0, src.length); }
    public ShortBuffer put(int index, short[] src) {
        check(index, src.length);
        for (int i = 0; i < src.length; i++) set(index + i, src[i]);
        return this;
    }
    public ShortBuffer put(ShortBuffer src) {
        if (src == this) throw new IllegalArgumentException("The source buffer is this buffer");
        int n = src.remaining();
        int p = nextPut(n);
        for (int i = 0; i < n; i++) set(p + i, src.get());
        return this;
    }
    public ShortBuffer slice() {
        int n = remaining();
        return ha != null ? new ShortBuffer(ha, offset + position, -1, 0, n, n, readOnly)
                          : new ShortBuffer(bb, offset + position * 2, bigEndian, readOnly, n);
    }
    public ShortBuffer duplicate() { return view(mark, position, limit, capacity, offset, readOnly); }
    public ShortBuffer asReadOnlyBuffer() { return view(mark, position, limit, capacity, offset, true); }
    public ShortBuffer compact() {
        int n = remaining();
        for (int i = 0; i < n; i++) set(i, at(position + i));
        position = n; limit = capacity; mark = -1;
        return this;
    }
    public ByteOrder order() { return ha != null ? ByteOrder.nativeOrder() : (bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN); }
    public final boolean hasArray() { return ha != null && !readOnly; }
    public final short[] array() {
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

    public ShortBuffer position(int p) { super.position(p); return this; }
    public ShortBuffer limit(int l) { super.limit(l); return this; }
    public ShortBuffer mark() { super.mark(); return this; }
    public ShortBuffer reset() { super.reset(); return this; }
    public ShortBuffer clear() { super.clear(); return this; }
    public ShortBuffer flip() { super.flip(); return this; }
    public ShortBuffer rewind() { super.rewind(); return this; }

    public int compareTo(ShortBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            short a = get(position + i), b = o.get(o.position + i);
            int c = Integer.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - o.remaining();
    }
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShortBuffer b) || remaining() != b.remaining()) return false;
        return compareTo(b) == 0;
    }
    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
    public String toString() {
        return "java.nio.ShortBuffer[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
