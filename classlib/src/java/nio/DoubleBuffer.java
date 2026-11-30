/* jvmrecomp classlib -- our own java.nio.DoubleBuffer (MIT): its own double[]
 * (allocate, wrap) or a view on a ByteBuffer's bytes (asXBuffer). */
package java.nio;

public class DoubleBuffer extends Buffer implements Comparable<DoubleBuffer> {
    final double[] ha;              /* own storage, or null for a view */
    final int offset;            /* element index into ha, or byte index into bb */
    final ByteBuffer bb;
    final boolean bigEndian, readOnly;

    DoubleBuffer(double[] ha, int offset, int mark, int pos, int lim, int cap, boolean readOnly) {
        super(mark, pos, lim, cap);
        this.ha = ha; this.offset = offset; this.bb = null; this.bigEndian = false; this.readOnly = readOnly;
    }
    DoubleBuffer(ByteBuffer bb, int byteOffset, boolean bigEndian, boolean readOnly, int cap) {
        super(-1, 0, cap, cap);
        this.ha = null; this.offset = byteOffset; this.bb = bb; this.bigEndian = bigEndian; this.readOnly = readOnly;
    }
    private DoubleBuffer view(int mark, int pos, int lim, int cap, int off, boolean ro) {
        DoubleBuffer b = ha != null ? new DoubleBuffer(ha, off, mark, pos, lim, cap, ro)
                               : new DoubleBuffer(bb, off, bigEndian, ro, cap);
        if (ha == null) { b.limit(lim); b.position(pos); if (mark >= 0) { b.position(mark); b.mark(); b.position(pos); } }
        return b;
    }
    public static DoubleBuffer allocate(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new DoubleBuffer(new double[n], 0, -1, 0, n, n, false);
    }
    public static DoubleBuffer wrap(double[] a, int off, int len) {
        if (off < 0 || len < 0 || off + len > a.length) throw new IndexOutOfBoundsException();
        return new DoubleBuffer(a, 0, -1, off, off + len, a.length, false);
    }
    public static DoubleBuffer wrap(double[] a) { return wrap(a, 0, a.length); }

    private double at(int i) {
        if (ha != null) return ha[offset + i];
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        long b = bb.load(offset + i * 8, 8);
        bb.bigEndian = be;
        return Double.longBitsToDouble(b);
    }
    private void set(int i, double v) {
        if (readOnly) throw new ReadOnlyBufferException();
        if (ha != null) { ha[offset + i] = v; return; }
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        bb.store(offset + i * 8, 8, Double.doubleToRawLongBits(v));
        bb.bigEndian = be;
    }
    public double get() { return at(nextGet()); }
    public double get(int i) { return at(check(i)); }
    public DoubleBuffer put(double v) { set(nextPut(), v); return this; }
    public DoubleBuffer put(int i, double v) { set(check(i), v); return this; }
    public DoubleBuffer get(double[] dst, int off, int len) {
        if (off < 0 || len < 0 || off + len > dst.length) throw new IndexOutOfBoundsException();
        int p = nextGet(len);
        for (int i = 0; i < len; i++) dst[off + i] = at(p + i);
        return this;
    }
    public DoubleBuffer get(double[] dst) { return get(dst, 0, dst.length); }
    public DoubleBuffer get(int index, double[] dst) {
        check(index, dst.length);
        for (int i = 0; i < dst.length; i++) dst[i] = at(index + i);
        return this;
    }
    public DoubleBuffer put(double[] src, int off, int len) {
        if (off < 0 || len < 0 || off + len > src.length) throw new IndexOutOfBoundsException();
        int p = nextPut(len);
        for (int i = 0; i < len; i++) set(p + i, src[off + i]);
        return this;
    }
    public final DoubleBuffer put(double[] src) { return put(src, 0, src.length); }
    public DoubleBuffer put(int index, double[] src) {
        check(index, src.length);
        for (int i = 0; i < src.length; i++) set(index + i, src[i]);
        return this;
    }
    public DoubleBuffer put(DoubleBuffer src) {
        if (src == this) throw new IllegalArgumentException("The source buffer is this buffer");
        int n = src.remaining();
        int p = nextPut(n);
        for (int i = 0; i < n; i++) set(p + i, src.get());
        return this;
    }
    public DoubleBuffer slice() {
        int n = remaining();
        return ha != null ? new DoubleBuffer(ha, offset + position, -1, 0, n, n, readOnly)
                          : new DoubleBuffer(bb, offset + position * 8, bigEndian, readOnly, n);
    }
    public DoubleBuffer duplicate() { return view(mark, position, limit, capacity, offset, readOnly); }
    public DoubleBuffer asReadOnlyBuffer() { return view(mark, position, limit, capacity, offset, true); }
    public DoubleBuffer compact() {
        int n = remaining();
        for (int i = 0; i < n; i++) set(i, at(position + i));
        position = n; limit = capacity; mark = -1;
        return this;
    }
    public ByteOrder order() { return ha != null ? ByteOrder.nativeOrder() : (bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN); }
    public final boolean hasArray() { return ha != null && !readOnly; }
    public final double[] array() {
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

    public DoubleBuffer position(int p) { super.position(p); return this; }
    public DoubleBuffer limit(int l) { super.limit(l); return this; }
    public DoubleBuffer mark() { super.mark(); return this; }
    public DoubleBuffer reset() { super.reset(); return this; }
    public DoubleBuffer clear() { super.clear(); return this; }
    public DoubleBuffer flip() { super.flip(); return this; }
    public DoubleBuffer rewind() { super.rewind(); return this; }

    public int compareTo(DoubleBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            double a = get(position + i), b = o.get(o.position + i);
            int c = Double.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - o.remaining();
    }
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DoubleBuffer b) || remaining() != b.remaining()) return false;
        return compareTo(b) == 0;
    }
    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
    public String toString() {
        return "java.nio.DoubleBuffer[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
