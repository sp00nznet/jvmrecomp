/* jvmrecomp classlib -- our own java.nio.IntBuffer (MIT): its own int[]
 * (allocate, wrap) or a view on a ByteBuffer's bytes (asXBuffer). */
package java.nio;

public class IntBuffer extends Buffer implements Comparable<IntBuffer> {
    final int[] ha;              /* own storage, or null for a view */
    final int offset;            /* element index into ha, or byte index into bb */
    final ByteBuffer bb;
    final boolean bigEndian, readOnly;

    IntBuffer(int[] ha, int offset, int mark, int pos, int lim, int cap, boolean readOnly) {
        super(mark, pos, lim, cap);
        this.ha = ha; this.offset = offset; this.bb = null; this.bigEndian = false; this.readOnly = readOnly;
    }
    IntBuffer(ByteBuffer bb, int byteOffset, boolean bigEndian, boolean readOnly, int cap) {
        super(-1, 0, cap, cap);
        this.ha = null; this.offset = byteOffset; this.bb = bb; this.bigEndian = bigEndian; this.readOnly = readOnly;
    }
    private IntBuffer view(int mark, int pos, int lim, int cap, int off, boolean ro) {
        IntBuffer b = ha != null ? new IntBuffer(ha, off, mark, pos, lim, cap, ro)
                               : new IntBuffer(bb, off, bigEndian, ro, cap);
        if (ha == null) { b.limit(lim); b.position(pos); if (mark >= 0) { b.position(mark); b.mark(); b.position(pos); } }
        return b;
    }
    public static IntBuffer allocate(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new IntBuffer(new int[n], 0, -1, 0, n, n, false);
    }
    public static IntBuffer wrap(int[] a, int off, int len) {
        if (off < 0 || len < 0 || off + len > a.length) throw new IndexOutOfBoundsException();
        return new IntBuffer(a, 0, -1, off, off + len, a.length, false);
    }
    public static IntBuffer wrap(int[] a) { return wrap(a, 0, a.length); }

    private int at(int i) {
        if (ha != null) return ha[offset + i];
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        long b = bb.load(offset + i * 4, 4);
        bb.bigEndian = be;
        return (int) b;
    }
    private void set(int i, int v) {
        if (readOnly) throw new ReadOnlyBufferException();
        if (ha != null) { ha[offset + i] = v; return; }
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        bb.store(offset + i * 4, 4, (long) v);
        bb.bigEndian = be;
    }
    public int get() { return at(nextGet()); }
    public int get(int i) { return at(check(i)); }
    public IntBuffer put(int v) { set(nextPut(), v); return this; }
    public IntBuffer put(int i, int v) { set(check(i), v); return this; }
    public IntBuffer get(int[] dst, int off, int len) {
        if (off < 0 || len < 0 || off + len > dst.length) throw new IndexOutOfBoundsException();
        int p = nextGet(len);
        for (int i = 0; i < len; i++) dst[off + i] = at(p + i);
        return this;
    }
    public IntBuffer get(int[] dst) { return get(dst, 0, dst.length); }
    public IntBuffer get(int index, int[] dst) {
        check(index, dst.length);
        for (int i = 0; i < dst.length; i++) dst[i] = at(index + i);
        return this;
    }
    public IntBuffer put(int[] src, int off, int len) {
        if (off < 0 || len < 0 || off + len > src.length) throw new IndexOutOfBoundsException();
        int p = nextPut(len);
        for (int i = 0; i < len; i++) set(p + i, src[off + i]);
        return this;
    }
    public final IntBuffer put(int[] src) { return put(src, 0, src.length); }
    public IntBuffer put(int index, int[] src) {
        check(index, src.length);
        for (int i = 0; i < src.length; i++) set(index + i, src[i]);
        return this;
    }
    public IntBuffer put(IntBuffer src) {
        if (src == this) throw new IllegalArgumentException("The source buffer is this buffer");
        int n = src.remaining();
        int p = nextPut(n);
        for (int i = 0; i < n; i++) set(p + i, src.get());
        return this;
    }
    public IntBuffer slice() {
        int n = remaining();
        return ha != null ? new IntBuffer(ha, offset + position, -1, 0, n, n, readOnly)
                          : new IntBuffer(bb, offset + position * 4, bigEndian, readOnly, n);
    }
    public IntBuffer duplicate() { return view(mark, position, limit, capacity, offset, readOnly); }
    public IntBuffer asReadOnlyBuffer() { return view(mark, position, limit, capacity, offset, true); }
    public IntBuffer compact() {
        int n = remaining();
        for (int i = 0; i < n; i++) set(i, at(position + i));
        position = n; limit = capacity; mark = -1;
        return this;
    }
    public ByteOrder order() { return ha != null ? ByteOrder.nativeOrder() : (bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN); }
    public final boolean hasArray() { return ha != null && !readOnly; }
    public final int[] array() {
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

    public IntBuffer position(int p) { super.position(p); return this; }
    public IntBuffer limit(int l) { super.limit(l); return this; }
    public IntBuffer mark() { super.mark(); return this; }
    public IntBuffer reset() { super.reset(); return this; }
    public IntBuffer clear() { super.clear(); return this; }
    public IntBuffer flip() { super.flip(); return this; }
    public IntBuffer rewind() { super.rewind(); return this; }

    public int compareTo(IntBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            int a = get(position + i), b = o.get(o.position + i);
            int c = Integer.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - o.remaining();
    }
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IntBuffer b) || remaining() != b.remaining()) return false;
        return compareTo(b) == 0;
    }
    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
    public String toString() {
        return "java.nio.IntBuffer[pos=" + position + " lim=" + limit + " cap=" + capacity + "]";
    }
}
