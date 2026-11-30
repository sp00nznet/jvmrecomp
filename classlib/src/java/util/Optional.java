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
    public T orElseGet(java.util.function.Supplier<? extends T> s) { return value != null ? value : s.get(); }
    public T orElseThrow() { return get(); }
    public <X extends Throwable> T orElseThrow(java.util.function.Supplier<? extends X> s) throws X {
        if (value == null) throw s.get();
        return value;
    }
    public void ifPresent(java.util.function.Consumer<? super T> c) { if (value != null) c.accept(value); }
    public void ifPresentOrElse(java.util.function.Consumer<? super T> c, Runnable r) { if (value != null) c.accept(value); else r.run(); }
    public <U> Optional<U> map(java.util.function.Function<? super T, ? extends U> f) {
        return value == null ? empty() : ofNullable(f.apply(value));
    }
    public <U> Optional<U> flatMap(java.util.function.Function<? super T, ? extends Optional<? extends U>> f) {
        return value == null ? empty() : (Optional<U>) f.apply(value);
    }
    public Optional<T> filter(java.util.function.Predicate<? super T> p) { return value != null && p.test(value) ? this : empty(); }
    public boolean equals(Object o) { return o instanceof Optional<?> x && Objects.equals(x.value, value); }
    public int hashCode() { return Objects.hashCode(value); }
    public String toString() { return value != null ? "Optional[" + value + "]" : "Optional.empty"; }
}
