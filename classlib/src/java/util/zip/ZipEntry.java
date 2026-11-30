/* jvmrecomp classlib -- our own java.util.zip.ZipEntry (MIT): an entry's
 * fields (commons-compress's ZipArchiveEntry extends it). */
package java.util.zip;

import java.nio.file.attribute.FileTime;

public class ZipEntry implements Cloneable {
    public static final int STORED = 0, DEFLATED = 8;
    String name, comment;
    long time = -1, size = -1, csize = -1, crc = -1;
    int method = -1;
    byte[] extra;
    FileTime mtime, atime, ctime;

    public ZipEntry(String name) {
        if (name == null) throw new NullPointerException("name");
        if (name.length() > 0xffff) throw new IllegalArgumentException("entry name too long");
        this.name = name;
    }
    public ZipEntry(ZipEntry e) {
        name = e.name; comment = e.comment; time = e.time; size = e.size; csize = e.csize; crc = e.crc;
        method = e.method; extra = e.extra; mtime = e.mtime; atime = e.atime; ctime = e.ctime;
    }
    public String getName() { return name; }
    public void setTime(long t) { time = t; mtime = null; }
    public long getTime() { return mtime != null ? mtime.toMillis() : time; }
    public ZipEntry setLastModifiedTime(FileTime t) { mtime = t; time = t.toMillis(); return this; }
    public FileTime getLastModifiedTime() { return mtime != null ? mtime : time == -1 ? null : FileTime.fromMillis(time); }
    public ZipEntry setLastAccessTime(FileTime t) { atime = t; return this; }
    public FileTime getLastAccessTime() { return atime; }
    public ZipEntry setCreationTime(FileTime t) { ctime = t; return this; }
    public FileTime getCreationTime() { return ctime; }
    public void setSize(long s) { if (s < 0) throw new IllegalArgumentException("invalid entry size"); size = s; }
    public long getSize() { return size; }
    public long getCompressedSize() { return csize; }
    public void setCompressedSize(long s) { csize = s; }
    public void setCrc(long c) {
        if (c < 0 || c > 0xFFFFFFFFL) throw new IllegalArgumentException("invalid entry crc-32");
        crc = c;
    }
    public long getCrc() { return crc; }
    public void setMethod(int m) {
        if (m != STORED && m != DEFLATED) throw new IllegalArgumentException("invalid compression method");
        method = m;
    }
    public int getMethod() { return method; }
    public void setExtra(byte[] e) {
        if (e != null && e.length > 0xffff) throw new IllegalArgumentException("invalid extra field length");
        extra = e;
    }
    public byte[] getExtra() { return extra; }
    public void setComment(String c) { comment = c; }
    public String getComment() { return comment; }
    public boolean isDirectory() { return name.endsWith("/"); }
    public String toString() { return name; }
    public int hashCode() { return name.hashCode(); }
    public Object clone() {
        try {
            ZipEntry e = (ZipEntry) super.clone();
            e.extra = extra == null ? null : extra.clone();
            return e;
        } catch (CloneNotSupportedException x) { throw new InternalError(x); }
    }
}
