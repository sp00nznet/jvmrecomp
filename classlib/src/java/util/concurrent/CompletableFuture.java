/* jvmrecomp classlib -- our own java.util.concurrent.CompletableFuture (MIT).
 * A result or a throwable, set once under the future's monitor, plus the
 * actions waiting on it, which run on the completing thread (or right away
 * when the future is already done). Dependent stages complete exceptionally
 * with a CompletionException around the cause, as the JDK's do.
 * ponytail: the ...Async variants beyond the common ones are left out;
 * add them when a program calls them. */
package java.util.concurrent;

import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class CompletableFuture<T> implements Future<T>, CompletionStage<T> {
    private static final Object NIL = new Object();
    private Object result;        /* null: pending; NIL: null value */
    private Throwable ex;
    private ArrayList<Runnable> waiting;

    public CompletableFuture() {}

    private static Executor defaultExecutor() { return ForkJoinPool.commonPool(); }
    static CompletionException wrap(Throwable t) {
        return t instanceof CompletionException ? (CompletionException) t : new CompletionException(t);
    }

    private boolean finish(Object value, Throwable t) {
        ArrayList<Runnable> run;
        synchronized (this) {
            if (result != null || ex != null) return false;
            if (t != null) ex = t; else result = value == null ? NIL : value;
            run = waiting;
            waiting = null;
            notifyAll();
        }
        if (run != null) for (Runnable r : run) r.run();
        return true;
    }
    private void onDone(Runnable r) {
        synchronized (this) {
            if (result == null && ex == null) {
                if (waiting == null) waiting = new ArrayList<>();
                waiting.add(r);
                return;
            }
        }
        r.run();
    }
    @SuppressWarnings("unchecked")
    private synchronized T value() { return result == NIL ? null : (T) result; }
    private synchronized Throwable failure() { return ex; }

    public boolean complete(T value) { return finish(value, null); }
    public boolean completeExceptionally(Throwable t) {
        if (t == null) throw new NullPointerException();
        return finish(null, t);
    }
    public boolean cancel(boolean mayInterruptIfRunning) {
        return finish(null, new CancellationException()) || isCancelled();
    }
    public synchronized boolean isDone() { return result != null || ex != null; }
    public synchronized boolean isCancelled() { return ex instanceof CancellationException; }
    public synchronized boolean isCompletedExceptionally() { return ex != null; }
    public void obtrudeValue(T value) { synchronized (this) { result = value == null ? NIL : value; ex = null; notifyAll(); } }

    public static <U> CompletableFuture<U> completedFuture(U value) { CompletableFuture<U> f = new CompletableFuture<>(); f.complete(value); return f; }
    public static <U> CompletableFuture<U> failedFuture(Throwable t) { CompletableFuture<U> f = new CompletableFuture<>(); f.completeExceptionally(t); return f; }
    public static <U> CompletableFuture<U> supplyAsync(Supplier<U> s) { return supplyAsync(s, defaultExecutor()); }
    public static <U> CompletableFuture<U> supplyAsync(Supplier<U> s, Executor e) {
        if (s == null) throw new NullPointerException();
        CompletableFuture<U> f = new CompletableFuture<>();
        e.execute(() -> {
            U v;
            try { v = s.get(); } catch (Throwable t) { f.finish(null, wrap(t)); return; }
            f.complete(v);
        });
        return f;
    }
    public static CompletableFuture<Void> runAsync(Runnable r) { return runAsync(r, defaultExecutor()); }
    public static CompletableFuture<Void> runAsync(Runnable r, Executor e) {
        if (r == null) throw new NullPointerException();
        CompletableFuture<Void> f = new CompletableFuture<>();
        e.execute(() -> {
            try { r.run(); } catch (Throwable t) { f.finish(null, wrap(t)); return; }
            f.complete(null);
        });
        return f;
    }

    /* ---- waiting ---- */
    private synchronized void await() throws InterruptedException { while (result == null && ex == null) wait(); }
    public T get() throws InterruptedException, ExecutionException {
        await();
        return reportGet();
    }
    public T get(long timeout, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        long end = System.nanoTime() + unit.toNanos(timeout);
        synchronized (this) {
            while (result == null && ex == null) {
                long left = end - System.nanoTime();
                if (left <= 0) throw new TimeoutException();
                wait(Math.max(1, left / 1000000));
            }
        }
        return reportGet();
    }
    private T reportGet() throws ExecutionException {
        Throwable t = failure();
        if (t == null) return value();
        if (t instanceof CancellationException) throw (CancellationException) t;
        if (t instanceof CompletionException && t.getCause() != null) t = t.getCause();
        throw new ExecutionException(t);
    }
    public T join() {
        boolean intr = false;
        for (;;) {
            try { await(); break; } catch (InterruptedException e) { intr = true; }
        }
        if (intr) Thread.currentThread().interrupt();
        return reportJoin();
    }
    private T reportJoin() {
        Throwable t = failure();
        if (t == null) return value();
        if (t instanceof CancellationException) throw (CancellationException) t;
        throw wrap(t);
    }
    public T getNow(T valueIfAbsent) { return isDone() ? reportJoin() : valueIfAbsent; }
    public T resultNow() {
        if (!isDone() || failure() != null) throw new IllegalStateException();
        return value();
    }

    /* ---- dependent stages ---- */
    public <U> CompletableFuture<U> thenApply(Function<? super T, ? extends U> fn) {
        CompletableFuture<U> d = new CompletableFuture<>();
        onDone(() -> {
            Throwable t = failure();
            if (t != null) { d.finish(null, wrap(t)); return; }
            U u;
            try { u = fn.apply(value()); } catch (Throwable x) { d.finish(null, wrap(x)); return; }
            d.complete(u);
        });
        return d;
    }
    public CompletableFuture<Void> thenAccept(Consumer<? super T> action) {
        return thenApply(v -> { action.accept(v); return null; });
    }
    public CompletableFuture<Void> thenRun(Runnable action) {
        return thenApply(v -> { action.run(); return null; });
    }
    public <U> CompletableFuture<U> thenApplyAsync(Function<? super T, ? extends U> fn) { return thenApplyAsync(fn, defaultExecutor()); }
    public <U> CompletableFuture<U> thenApplyAsync(Function<? super T, ? extends U> fn, Executor e) {
        return thenCompose(v -> supplyAsync(() -> fn.apply(v), e));
    }
    public CompletableFuture<Void> thenAcceptAsync(Consumer<? super T> action) {
        return thenCompose(v -> runAsync(() -> action.accept(v)));
    }
    public CompletableFuture<Void> thenRunAsync(Runnable action) { return thenCompose(v -> runAsync(action)); }
    public <U> CompletableFuture<U> thenCompose(Function<? super T, ? extends CompletionStage<U>> fn) {
        CompletableFuture<U> d = new CompletableFuture<>();
        onDone(() -> {
            Throwable t = failure();
            if (t != null) { d.finish(null, wrap(t)); return; }
            CompletableFuture<U> next;
            try { next = fn.apply(value()).toCompletableFuture(); } catch (Throwable x) { d.finish(null, wrap(x)); return; }
            next.onDone(() -> {
                Throwable t2 = next.failure();
                if (t2 != null) d.finish(null, wrap(t2)); else d.complete(next.value());
            });
        });
        return d;
    }
    public <U, V> CompletableFuture<V> thenCombine(CompletionStage<? extends U> other, BiFunction<? super T, ? super U, ? extends V> fn) {
        return thenCompose(a -> other.toCompletableFuture().thenApply(b -> fn.apply(a, b)));
    }
    public <U> CompletableFuture<Void> thenAcceptBoth(CompletionStage<? extends U> other, BiConsumer<? super T, ? super U> action) {
        return thenCompose(a -> other.toCompletableFuture().<Void>thenApply(b -> { action.accept(a, b); return null; }));
    }
    public CompletableFuture<T> whenComplete(BiConsumer<? super T, ? super Throwable> action) {
        CompletableFuture<T> d = new CompletableFuture<>();
        onDone(() -> whenDone(action, d));
        return d;
    }
    public CompletableFuture<T> whenCompleteAsync(BiConsumer<? super T, ? super Throwable> action) {
        CompletableFuture<T> d = new CompletableFuture<>();
        onDone(() -> defaultExecutor().execute(() -> whenDone(action, d)));
        return d;
    }
    private void whenDone(BiConsumer<? super T, ? super Throwable> action, CompletableFuture<T> d) {
        Throwable t = failure();
        T v = t == null ? value() : null;
        try { action.accept(v, t); } catch (Throwable x) {
            if (t == null) { d.finish(null, wrap(x)); return; }
        }
        if (t != null) d.finish(null, wrap(t)); else d.complete(v);
    }
    public <U> CompletableFuture<U> handle(BiFunction<? super T, Throwable, ? extends U> fn) {
        CompletableFuture<U> d = new CompletableFuture<>();
        onDone(() -> {
            Throwable t = failure();
            U u;
            try { u = fn.apply(t == null ? value() : null, t); } catch (Throwable x) { d.finish(null, wrap(x)); return; }
            d.complete(u);
        });
        return d;
    }
    public CompletableFuture<T> exceptionally(Function<Throwable, ? extends T> fn) {
        CompletableFuture<T> d = new CompletableFuture<>();
        onDone(() -> {
            Throwable t = failure();
            if (t == null) { d.complete(value()); return; }
            T v;
            try { v = fn.apply(t); } catch (Throwable x) { d.finish(null, wrap(x)); return; }
            d.complete(v);
        });
        return d;
    }
    public CompletableFuture<T> orTimeout(long timeout, TimeUnit unit) {
        if (!isDone()) Delayer.schedule(() -> completeExceptionally(new TimeoutException()), timeout, unit);
        return this;
    }
    public CompletableFuture<T> completeOnTimeout(T value, long timeout, TimeUnit unit) {
        if (!isDone()) Delayer.schedule(() -> complete(value), timeout, unit);
        return this;
    }
    public CompletableFuture<T> toCompletableFuture() { return this; }

    public static CompletableFuture<Void> allOf(CompletableFuture<?>... cfs) {
        CompletableFuture<Void> d = new CompletableFuture<>();
        if (cfs.length == 0) { d.complete(null); return d; }
        final int[] left = { cfs.length };
        for (CompletableFuture<?> f : cfs) {
            f.onDone(() -> {
                boolean last;
                synchronized (left) { last = --left[0] == 0; }
                if (!last) return;
                for (CompletableFuture<?> g : cfs) {
                    Throwable t = g.failure();
                    if (t != null) { d.finish(null, wrap(t)); return; }
                }
                d.complete(null);
            });
        }
        return d;
    }
    public static CompletableFuture<Object> anyOf(CompletableFuture<?>... cfs) {
        CompletableFuture<Object> d = new CompletableFuture<>();
        for (CompletableFuture<?> f : cfs) {
            f.onDone(() -> {
                Throwable t = f.failure();
                if (t != null) d.finish(null, wrap(t)); else d.complete(f.value());
            });
        }
        return d;
    }

    public String toString() {
        String s;
        synchronized (this) {
            int n = waiting == null ? 0 : waiting.size();
            s = ex != null ? "[Completed exceptionally: " + ex + "]" : result != null ? "[Completed normally]"
                : n == 0 ? "[Incomplete]" : "[Not completed, " + n + " dependents]";
        }
        return super.toString() + s;
    }

    /* one daemon thread for orTimeout/completeOnTimeout */
    static final class Delayer {
        private static ScheduledThreadPoolExecutor delayer;
        static synchronized void schedule(Runnable r, long t, TimeUnit u) {
            if (delayer == null) {
                delayer = new ScheduledThreadPoolExecutor(1, x -> {
                    Thread th = new Thread(x, "CompletableFutureDelayScheduler");
                    th.setDaemon(true);
                    return th;
                });
                delayer.setRemoveOnCancelPolicy(true);
            }
            delayer.schedule(r, t, u);
        }
    }
}
