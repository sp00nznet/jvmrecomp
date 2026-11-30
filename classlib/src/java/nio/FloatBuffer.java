/* jvmrecomp classlib -- our own java.nio.FloatBuffer (MIT): its own float[]
 * (allocate, wrap) or a view on a ByteBuffer's bytes (asXBuffer). */
package java.nio;

public class FloatBuffer extends Buffer implements Comparable<FloatBuffer> {
    final float[] ha;              /* own storage, or null for a view */
    final int offset;            /* element index into ha, or byte index into bb */
    final ByteBuffer bb;
    final boolean bigEndian, readOnly;

    FloatBuffer(float[] ha, int offset, int mark, int pos, int lim, int cap, boolean readOnly) {
        super(mark, pos, lim, cap);
        this.ha = ha; this.offset = offset; this.bb = null; this.bigEndian = false; this.readOnly = readOnly;
    }
    FloatBuffer(ByteBuffer bb, int byteOffset, boolean bigEndian, boolean readOnly, int cap) {
        super(-1, 0, cap, cap);
        this.ha = null; this.offset = byteOffset; this.bb = bb; this.bigEndian = bigEndian; this.readOnly = readOnly;
    }
    private FloatBuffer view(int mark, int pos, int lim, int cap, int off, boolean ro) {
        FloatBuffer b = ha != null ? new FloatBuffer(ha, off, mark, pos, lim, cap, ro)
                               : new FloatBuffer(bb, off, bigEndian, ro, cap);
        if (ha == null) { b.limit(lim); b.position(pos); if (mark >= 0) { b.position(mark); b.mark(); b.position(pos); } }
        return b;
    }
    public static FloatBuffer allocate(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new FloatBuffer(new float[n], 0, -1, 0, n, n, false);
    }
    public static FloatBuffer wrap(float[] a, int off, int len) {
        if (off < 0 || len < 0 || off + len > a.length) throw new IndexOutOfBoundsException();
        return new FloatBuffer(a, 0, -1, off, off + len, a.length, false);
    }
    public static FloatBuffer wrap(float[] a) { return wrap(a, 0, a.length); }

    private float at(int i) {
        if (ha != null) return ha[offset + i];
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        long b = bb.load(offset + i * 4, 4);
        bb.bigEndian = be;
        return Float.intBitsToFloat((int) b);
    }
    private void set(int i, float v) {
        if (readOnly) throw new ReadOnlyBufferException();
        if (ha != null) { ha[offset + i] = v; return; }
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        bb.store(offset + i * 4, 4, (long) Float.floatToRawIntBits(v));
        bb.bigEndian = be;
    }
    public float get() { return at(nextGet()); }
    public float get(int i) { return at(check(i)); }
    public FloatBuffer put(float v) { set(nextPut(), v); return this; }
    public FloatBuffer put(int i, float v) { set(check(i), v); return this; }
    public FloatBuffer get(float[] dst, int off, int len) {
        if (off < 0 || len < 0 || off + len > dst.length) throw new IndexOutOfBoundsException();
        int p = nextGet(len);
        for (int i = 0; i < len; i++) dst[off + i] = at(p + i);
        return this;
    }
    public FloatBuffer get(float[] dst) { return get(dst, 0, dst.length); }
    public FloatBuffer get(int index, float[] dst) {
        check(index, dst.length);
        for (int i = 0; i < dst.length; i++) dst[i] = at(index + i);
        return this;
    }
    public FloatBuffer put(float[] src, int off, int len) {
        if (off < 0 || len < 0 || off + len > src.length) throw new IndexOutOfBoundsException();
        int p = nextPut(len);
        for (int i = 0; i < len; i++) set(p + i, src[off + i]);
        return this;
    }
    public final FloatBuffer put(float[] src) { return put(src, 0, src.length); }
    public FloatBuffer put(int index, float[] src) {
        check(index, src.length);
        for (int i = 0; i < src.length; i++) set(index + i, src[i]);
        return this;
    }
    public FloatBuffer put(FloatBuffer src) {
        if (src == this) throw new IllegalArgumentException("The source buffer is this buffer");
        int n = src.remaining();
        int p = nextPut(n);
        for (int i = 0; i < n; i++) set(p + i, src.get());
        return this;
    }
    public FloatBuffer slice() {
        int n = remaining();
        return ha != null ? new FloatBuffer(ha, offset + position, -1, 0, n, n, readOnly)
                          : new FloatBuffer(bb, offset + position * 4, bigEndian, readOnly, n);
    }
    public FloatBuffer duplicate() { return view(mark, position, limit, capacity, offset, readOnly); }
    public FloatBuffer asReadOnlyBuffer() { return view(mark, position, limit, capacity, offset, true); }
    public FloatBuffer compact() {
        int n = remaining();
        for (int i = 0; i < n; i++) set(i, at(position + i));
        position = n; limit = capacity; mark = -1;
        return this;
    }
    public ByteOrder order() { return ha != null ? ByteOrder.nativeOrder() : (bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN); }
    public final boolean hasArray() { return ha != null && !readOnly; }
    public final float[] array() {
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

    public FloatBuffer position(int p) { super.position(p); return this; }
    public FloatBuffer limit(int l) { super.limit(l); return this; }
    public FloatBuffer mark() { super.mark(); return this; }
    public FloatBuffer reset() { super.reset(); return this; }
    public FloatBuffer clear() { super.clear(); return this; }
    public FloatBuffer flip() { super.flip(); return this; }
    public FloatBuffer rewind() { super.rewind(); return this; }

    public int compareTo(FloatBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            float a = get(position + i), b = o.get(o.position + i);
            int c = Float.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - o.remaining();
    }
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FloatBuffer b) || remaining() != b.remaining()) return false;
        return compareTo(b) == 0;
    }
    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
    public String toString() {
        return "java.nio.FloatBuffer[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
