/* jvmrecomp classlib -- our own java.nio.file.attribute.FileTime (MIT). */
package java.nio.file.attribute;

import java.util.concurrent.TimeUnit;

public final class FileTime implements Comparable<FileTime> {
    private final long millis;
    private FileTime(long millis) { this.millis = millis; }
    public static FileTime fromMillis(long ms) { return new FileTime(ms); }
    public static FileTime from(long v, TimeUnit unit) { return new FileTime(unit.toMillis(v)); }
    public long toMillis() { return millis; }
    public long to(TimeUnit unit) { return unit.convert(millis, TimeUnit.MILLISECONDS); }
    public int compareTo(FileTime o) { return Long.compare(millis, o.millis); }
    public boolean equals(Object o) { return o instanceof FileTime t && t.millis == millis; }
    public int hashCode() { return Long.hashCode(millis); }
    public String toString() { return Long.toString(millis); }
}
