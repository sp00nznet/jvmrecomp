/* jvmrecomp classlib -- our own java.nio.CharBuffer (MIT): its own char[]
 * (allocate, wrap) or a view on a ByteBuffer's bytes (asXBuffer). */
package java.nio;

public class CharBuffer extends Buffer implements Comparable<CharBuffer>, CharSequence {
    final char[] ha;              /* own storage, or null for a view */
    final int offset;            /* element index into ha, or byte index into bb */
    final ByteBuffer bb;
    final boolean bigEndian, readOnly;

    CharBuffer(char[] ha, int offset, int mark, int pos, int lim, int cap, boolean readOnly) {
        super(mark, pos, lim, cap);
        this.ha = ha; this.offset = offset; this.bb = null; this.bigEndian = false; this.readOnly = readOnly;
    }
    CharBuffer(ByteBuffer bb, int byteOffset, boolean bigEndian, boolean readOnly, int cap) {
        super(-1, 0, cap, cap);
        this.ha = null; this.offset = byteOffset; this.bb = bb; this.bigEndian = bigEndian; this.readOnly = readOnly;
    }
    private CharBuffer view(int mark, int pos, int lim, int cap, int off, boolean ro) {
        CharBuffer b = ha != null ? new CharBuffer(ha, off, mark, pos, lim, cap, ro)
                               : new CharBuffer(bb, off, bigEndian, ro, cap);
        if (ha == null) { b.limit(lim); b.position(pos); if (mark >= 0) { b.position(mark); b.mark(); b.position(pos); } }
        return b;
    }
    public static CharBuffer allocate(int n) {
        if (n < 0) throw new IllegalArgumentException("capacity < 0: " + n);
        return new CharBuffer(new char[n], 0, -1, 0, n, n, false);
    }
    public static CharBuffer wrap(char[] a, int off, int len) {
        if (off < 0 || len < 0 || off + len > a.length) throw new IndexOutOfBoundsException();
        return new CharBuffer(a, 0, -1, off, off + len, a.length, false);
    }
    public static CharBuffer wrap(char[] a) { return wrap(a, 0, a.length); }

    private char at(int i) {
        if (ha != null) return ha[offset + i];
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        long b = bb.load(offset + i * 2, 2);
        bb.bigEndian = be;
        return (char) b;
    }
    private void set(int i, char v) {
        if (readOnly) throw new ReadOnlyBufferException();
        if (ha != null) { ha[offset + i] = v; return; }
        boolean be = bb.bigEndian; bb.bigEndian = bigEndian;
        bb.store(offset + i * 2, 2, (long) v);
        bb.bigEndian = be;
    }
    public char get() { return at(nextGet()); }
    public char get(int i) { return at(check(i)); }
    public CharBuffer put(char v) { set(nextPut(), v); return this; }
    public CharBuffer put(int i, char v) { set(check(i), v); return this; }
    public CharBuffer get(char[] dst, int off, int len) {
        if (off < 0 || len < 0 || off + len > dst.length) throw new IndexOutOfBoundsException();
        int p = nextGet(len);
        for (int i = 0; i < len; i++) dst[off + i] = at(p + i);
        return this;
    }
    public CharBuffer get(char[] dst) { return get(dst, 0, dst.length); }
    public CharBuffer get(int index, char[] dst) {
        check(index, dst.length);
        for (int i = 0; i < dst.length; i++) dst[i] = at(index + i);
        return this;
    }
    public CharBuffer put(char[] src, int off, int len) {
        if (off < 0 || len < 0 || off + len > src.length) throw new IndexOutOfBoundsException();
        int p = nextPut(len);
        for (int i = 0; i < len; i++) set(p + i, src[off + i]);
        return this;
    }
    public final CharBuffer put(char[] src) { return put(src, 0, src.length); }
    public CharBuffer put(int index, char[] src) {
        check(index, src.length);
        for (int i = 0; i < src.length; i++) set(index + i, src[i]);
        return this;
    }
    public CharBuffer put(CharBuffer src) {
        if (src == this) throw new IllegalArgumentException("The source buffer is this buffer");
        int n = src.remaining();
        int p = nextPut(n);
        for (int i = 0; i < n; i++) set(p + i, src.get());
        return this;
    }
    public CharBuffer slice() {
        int n = remaining();
        return ha != null ? new CharBuffer(ha, offset + position, -1, 0, n, n, readOnly)
                          : new CharBuffer(bb, offset + position * 2, bigEndian, readOnly, n);
    }
    public CharBuffer duplicate() { return view(mark, position, limit, capacity, offset, readOnly); }
    public CharBuffer asReadOnlyBuffer() { return view(mark, position, limit, capacity, offset, true); }
    public CharBuffer compact() {
        int n = remaining();
        for (int i = 0; i < n; i++) set(i, at(position + i));
        position = n; limit = capacity; mark = -1;
        return this;
    }
    public ByteOrder order() { return ha != null ? ByteOrder.nativeOrder() : (bigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN); }
    public final boolean hasArray() { return ha != null && !readOnly; }
    public final char[] array() {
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

    public CharBuffer position(int p) { super.position(p); return this; }
    public CharBuffer limit(int l) { super.limit(l); return this; }
    public CharBuffer mark() { super.mark(); return this; }
    public CharBuffer reset() { super.reset(); return this; }
    public CharBuffer clear() { super.clear(); return this; }
    public CharBuffer flip() { super.flip(); return this; }
    public CharBuffer rewind() { super.rewind(); return this; }

    public int compareTo(CharBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            char a = get(position + i), b = o.get(o.position + i);
            int c = Integer.compare(a, b);
            if (c != 0) return c;
        }
        return remaining() - o.remaining();
    }
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CharBuffer b) || remaining() != b.remaining()) return false;
        return compareTo(b) == 0;
    }
    public int hashCode() {
        int h = 1;
        for (int i = limit - 1; i >= position; i--) h = 31 * h + (int) get(i);
        return h;
    }
    public static CharBuffer wrap(CharSequence s) {
        char[] a = s.toString().toCharArray();
        return new CharBuffer(a, 0, -1, 0, a.length, a.length, true);
    }
    public static CharBuffer wrap(CharSequence s, int start, int end) {
        CharBuffer b = wrap(s);
        b.limit(end); b.position(start);
        return b;
    }
    public final int length() { return remaining(); }
    public final char charAt(int i) { return get(position + check(i)); }
    public CharSequence subSequence(int start, int end) {
        CharBuffer b = duplicate();
        b.limit(position + end); b.position(position + start);
        return b;
    }
    public String toString() {
        StringBuilder sb = new StringBuilder(remaining());
        for (int i = position; i < limit; i++) sb.append(get(i));
        return sb.toString();
    }
    public CharBuffer put(String s) { for (int i = 0; i < s.length(); i++) put(s.charAt(i)); return this; }
    public CharBuffer append(CharSequence s) { return put(String.valueOf(s)); }
    public CharBuffer append(char c) { return put(c); }
}
