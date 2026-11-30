/* jvmrecomp classlib -- our own java.util.stream.Collectors (MIT). */
package java.util.stream;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class Collectors {
    private Collectors() {}
    public static <T> Collector<T, ?, List<T>> toList() {
        return Collector.<T, List<T>, List<T>>of(ArrayList::new, List::add, (a, b) -> { a.addAll(b); return a; }, x -> x);
    }
    public static <T> Collector<T, ?, List<T>> toUnmodifiableList() { return toList(); }
    public static <T> Collector<T, ?, Set<T>> toSet() {
        return Collector.<T, Set<T>, Set<T>>of(HashSet::new, Set::add, (a, b) -> { a.addAll(b); return a; }, x -> x);
    }
    public static <T> Collector<T, ?, Set<T>> toUnmodifiableSet() { return toSet(); }
    public static <T, K, U> Collector<T, ?, Map<K, U>> toMap(Function<? super T, ? extends K> k, Function<? super T, ? extends U> v) {
        return Collector.<T, Map<K, U>, Map<K, U>>of(HashMap::new, (m, t) -> {
            K key = k.apply(t);
            if (m.containsKey(key)) throw new IllegalStateException("Duplicate key " + key);
            m.put(key, v.apply(t));
        }, (a, b) -> { a.putAll(b); return a; }, x -> x);
    }
    public static Collector<CharSequence, ?, String> joining() { return joining(""); }
    public static Collector<CharSequence, ?, String> joining(CharSequence sep) {
        return Collector.<CharSequence, List<CharSequence>, String>of(ArrayList::new, List::add,
            (a, b) -> { a.addAll(b); return a; }, l -> {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < l.size(); i++) { if (i > 0) sb.append(sep); sb.append(l.get(i)); }
                return sb.toString();
            });
    }
}
