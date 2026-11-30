/* jvmrecomp classlib -- our own java.util.ServiceLoader (MIT).
 * ponytail: no providers. The closed world has no META-INF/services
 * discovery yet; callers fall back to their defaults (as with an empty
 * class path). A program that needs one gets its provider named by hand. */
package java.util;

public final class ServiceLoader<S> implements Iterable<S> {
    private final Class<S> service;
    private ServiceLoader(Class<S> service) { this.service = service; }
    public static <S> ServiceLoader<S> load(Class<S> service) { return new ServiceLoader<>(service); }
    public static <S> ServiceLoader<S> load(Class<S> service, ClassLoader loader) { return new ServiceLoader<>(service); }
    public static <S> ServiceLoader<S> loadInstalled(Class<S> service) { return new ServiceLoader<>(service); }
    public Iterator<S> iterator() { return new ArrayList<S>().iterator(); }
    public Optional<S> findFirst() { return Optional.empty(); }
    public java.util.stream.Stream<Provider<S>> stream() { return java.util.stream.StreamImpl.of(new ArrayList<Provider<S>>()); }
    public void reload() {}
    public String toString() { return "java.util.ServiceLoader[" + service.getName() + "]"; }
    public interface Provider<S> extends java.util.function.Supplier<S> {
        Class<? extends S> type();
        S get();
    }
}
