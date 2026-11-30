/* jvmrecomp classlib -- our own java.util.Optional (MIT). */
package java.util;

public final class Optional<T> {
    private static final Optional<?> EMPTY = new Optional<>(null);
    private final T value;
    private Optional(T v) { value = v; }
    public static <T> Optional<T> empty() { return (Optional<T>) EMPTY; }
    public static <T> Optional<T> of(T v) { return new Optional<>(Objects.requireNonNull(v)); }
    public static <T> Optional<T> ofNullable(T v) { return v == null ? empty() : new Optional<>(v); }
    public T get() {
        if (value == null) throw new NoSuchElementException("No value present");
        return value;
    }
    public boolean isPresent() { return value != null; }
    public boolean isEmpty() { return value == null; }
    public T orElse(T other) { return value != null ? value : other; }
    public String toString() { return value != null ? "Optional[" + value + "]" : "Optional.empty"; }
}
