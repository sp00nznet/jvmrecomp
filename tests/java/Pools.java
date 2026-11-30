/* uses classlib -- Pools: the classlib's executors (fixed, cached, single,
 * scheduled, a ThreadPoolExecutor at its limits), FutureTask,
 * CompletableFuture, CountDownLatch, Condition and PriorityQueue. */
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Pools {
    static void fixed() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<Long>> fs = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            final int n = i;
            fs.add(pool.submit(() -> { long s = 0; for (int k = 0; k <= n; k++) s += k; return s; }));
        }
        long total = 0;
        for (Future<Long> f : fs) total += f.get();
        System.out.println("fixed: " + total + " done " + fs.get(99).isDone());

        Future<?> bad = pool.submit(() -> { throw new IllegalStateException("boom"); });
        try { bad.get(); } catch (ExecutionException e) {
            System.out.println("task threw: " + e.getCause().getClass().getName() + " " + e.getCause().getMessage());
        }

        Future<String> named = pool.submit(() -> Thread.currentThread().getName());
        String nm = named.get();
        System.out.println("worker name: " + nm.startsWith("pool-") + " " + nm.contains("-thread-"));

        List<Callable<Integer>> cs = new ArrayList<>();
        for (int i = 1; i <= 10; i++) { final int n = i; cs.add(() -> n * n); }
        int sq = 0;
        for (Future<Integer> f : pool.invokeAll(cs)) sq += f.get();
        System.out.println("invokeAll: " + sq);

        Future<Integer> withResult = pool.submit(() -> { }, 42);
        System.out.println("submit(Runnable, T): " + withResult.get());

        pool.shutdown();
        try { pool.submit(() -> 1); } catch (RejectedExecutionException e) { System.out.println("after shutdown: rejected"); }
        System.out.println("terminated: " + pool.awaitTermination(5, TimeUnit.SECONDS) + " " + pool.isShutdown() + " " + pool.isTerminated());
    }

    static void cancel() throws Exception {
        ExecutorService one = Executors.newSingleThreadExecutor();
        CountDownLatch gate = new CountDownLatch(1);
        one.submit(() -> { gate.await(); return null; });
        Future<String> queued = one.submit(() -> "ran");
        System.out.println("cancel queued: " + queued.cancel(false) + " " + queued.isCancelled() + " " + queued.isDone());
        try { queued.get(); } catch (CancellationException e) { System.out.println("get: CancellationException"); }
        try { queued.get(10, TimeUnit.MILLISECONDS); } catch (CancellationException e) { System.out.println("timed get: CancellationException"); }
        Future<String> slow = one.submit(() -> "late");
        try { slow.get(20, TimeUnit.MILLISECONDS); } catch (TimeoutException e) { System.out.println("timed out while blocked"); }
        gate.countDown();
        System.out.println("then: " + slow.get());

        List<Integer> order = Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < 20; i++) { final int n = i; one.execute(() -> order.add(n)); }
        one.shutdown();
        one.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("single in order: " + order);

        FutureTask<Integer> ft = new FutureTask<>(() -> 7);
        System.out.println("FutureTask before: " + ft.isDone());
        ft.run();
        System.out.println("FutureTask after: " + ft.isDone() + " " + ft.get() + " cancel " + ft.cancel(true));
    }

    static void cached() throws Exception {
        ExecutorService pool = Executors.newCachedThreadPool();
        int n = 8;
        CountDownLatch all = new CountDownLatch(n);
        AtomicInteger met = new AtomicInteger();
        List<Future<?>> fs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            fs.add(pool.submit(() -> {
                all.countDown();
                if (all.await(5, TimeUnit.SECONDS)) met.incrementAndGet();
                return null;
            }));
        }
        for (Future<?> f : fs) f.get();
        System.out.println("cached: all " + met.get() + " ran at once, pool size " + ((ThreadPoolExecutor) pool).getLargestPoolSize());
        pool.shutdown();
        System.out.println("cached terminated: " + pool.awaitTermination(5, TimeUnit.SECONDS));
    }

    static void limits() throws Exception {
        CountDownLatch gate = new CountDownLatch(1);
        ThreadPoolExecutor tpe = new ThreadPoolExecutor(2, 4, 1, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(2));
        Runnable block = () -> { try { gate.await(); } catch (InterruptedException e) { } };
        int accepted = 0, rejected = 0;
        for (int i = 0; i < 7; i++) {
            try { tpe.execute(block); accepted++; } catch (RejectedExecutionException e) { rejected++; }
        }
        System.out.println("limits: accepted " + accepted + " rejected " + rejected + " pool " + tpe.getPoolSize() + " queued " + tpe.getQueue().size());
        tpe.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        String[] ranOn = new String[1];
        tpe.execute(() -> ranOn[0] = Thread.currentThread().getName());
        System.out.println("caller runs: " + ranOn[0]);
        gate.countDown();
        tpe.shutdown();
        System.out.println("limits terminated: " + tpe.awaitTermination(5, TimeUnit.SECONDS) + " completed " + tpe.getCompletedTaskCount() + " largest " + tpe.getLargestPoolSize());

        ThreadPoolExecutor now = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>());
        CountDownLatch started = new CountDownLatch(1);
        AtomicInteger interrupted = new AtomicInteger();
        now.execute(() -> {
            started.countDown();
            try { Thread.sleep(10000); } catch (InterruptedException e) { interrupted.incrementAndGet(); }
        });
        for (int i = 0; i < 3; i++) now.execute(() -> { });
        started.await();
        List<Runnable> left = now.shutdownNow();
        System.out.println("shutdownNow: " + left.size() + " never ran; terminated " + now.awaitTermination(5, TimeUnit.SECONDS) + " interrupted " + interrupted.get());
    }

    static void scheduled() throws Exception {
        ScheduledExecutorService ses = Executors.newScheduledThreadPool(2);
        long t0 = System.nanoTime();
        ScheduledFuture<String> later = ses.schedule(() -> "later", 50, TimeUnit.MILLISECONDS);
        System.out.println("scheduled: " + later.get() + " waited " + (System.nanoTime() - t0 >= 40000000L));
        AtomicInteger ticks = new AtomicInteger();
        CountDownLatch five = new CountDownLatch(5);
        ScheduledFuture<?> rate = ses.scheduleAtFixedRate(() -> { ticks.incrementAndGet(); five.countDown(); }, 0, 5, TimeUnit.MILLISECONDS);
        System.out.println("fixed rate: five ticks " + five.await(5, TimeUnit.SECONDS));
        System.out.println("cancel periodic: " + rate.cancel(false) + " " + rate.isCancelled());
        CountDownLatch three = new CountDownLatch(3);
        ScheduledFuture<?> delay = ses.scheduleWithFixedDelay(three::countDown, 1, 5, TimeUnit.MILLISECONDS);
        System.out.println("fixed delay: three runs " + three.await(5, TimeUnit.SECONDS));
        delay.cancel(true);
        List<String> order = Collections.synchronizedList(new ArrayList<>());
        ses.schedule(() -> order.add("c"), 60, TimeUnit.MILLISECONDS);
        ses.schedule(() -> order.add("a"), 20, TimeUnit.MILLISECONDS);
        ses.schedule(() -> order.add("b"), 40, TimeUnit.MILLISECONDS);
        ses.shutdown();
        System.out.println("delayed tasks run after shutdown: " + ses.awaitTermination(5, TimeUnit.SECONDS) + " " + order);
    }

    static void completable() throws Exception {
        CompletableFuture<Integer> a = CompletableFuture.supplyAsync(() -> 6);
        CompletableFuture<Integer> b = CompletableFuture.supplyAsync(() -> 7);
        System.out.println("combine: " + a.thenCombine(b, (x, y) -> x * y).thenApply(v -> "=" + v).join());
        System.out.println("compose: " + a.thenCompose(x -> CompletableFuture.supplyAsync(() -> x + 1)).get());

        CompletableFuture<Integer> bad = CompletableFuture.supplyAsync(() -> { throw new IllegalArgumentException("nope"); });
        try { bad.join(); } catch (CompletionException e) { System.out.println("join: CompletionException " + e.getCause().getMessage()); }
        try { bad.get(); } catch (ExecutionException e) { System.out.println("get: ExecutionException " + e.getCause().getClass().getName()); }
        System.out.println("exceptionally: " + bad.exceptionally(t -> -1).join() + " " + bad.isCompletedExceptionally());
        System.out.println("handle: " + bad.handle((v, t) -> t != null ? "failed " + t.getClass().getSimpleName() : "ok").join());
        System.out.println("thenApply skips: " + bad.thenApply(v -> v + 1).handle((v, t) -> t.getClass().getSimpleName() + "/" + t.getCause().getMessage()).join());

        CompletableFuture<String> manual = new CompletableFuture<>();
        StringBuilder seen = new StringBuilder();
        CompletableFuture<String> after = manual.whenComplete((v, t) -> seen.append("saw ").append(v));
        System.out.println("pending: " + manual.isDone() + " " + manual.getNow("absent"));
        System.out.println("complete: " + manual.complete("x") + " again " + manual.complete("y") + " " + after.join() + " " + seen);

        CompletableFuture<Void> raw = new CompletableFuture<>();
        raw.completeExceptionally(new java.io.IOException("io"));
        raw.whenComplete((v, t) -> System.out.println("whenComplete sees " + t.getClass().getSimpleName()));
        raw.exceptionally(t -> { System.out.println("exceptionally sees " + t.getClass().getSimpleName()); return null; });

        AtomicInteger sum = new AtomicInteger();
        CompletableFuture<?>[] parts = new CompletableFuture<?>[10];
        for (int i = 0; i < 10; i++) { final int n = i; parts[i] = CompletableFuture.runAsync(() -> sum.addAndGet(n)); }
        CompletableFuture.allOf(parts).join();
        System.out.println("allOf: " + sum.get());
        ExecutorService own = Executors.newFixedThreadPool(2);
        System.out.println("own executor: " + CompletableFuture.supplyAsync(() -> Thread.currentThread().getName().startsWith("pool-"), own).join());
        own.shutdown();
        CompletableFuture<String> never = new CompletableFuture<>();
        try { never.orTimeout(20, TimeUnit.MILLISECONDS).join(); }
        catch (CompletionException e) { System.out.println("orTimeout: " + e.getCause().getClass().getSimpleName()); }
        System.out.println("completeOnTimeout: " + new CompletableFuture<String>().completeOnTimeout("dflt", 10, TimeUnit.MILLISECONDS).join());
        CompletableFuture<String> c = new CompletableFuture<>();
        System.out.println("cancel: " + c.cancel(true) + " " + c.isCancelled() + " " + c.isCompletedExceptionally());
        try { c.join(); } catch (CancellationException e) { System.out.println("join cancelled: CancellationException"); }
    }

    static final ReentrantLock lock = new ReentrantLock();
    static final Condition notFull = lock.newCondition(), notEmpty = lock.newCondition();
    static final int[] ring = new int[4];
    static int head, count;

    static void put(int v) throws InterruptedException {
        lock.lock();
        try {
            while (count == ring.length) notFull.await();
            ring[(head + count) % ring.length] = v;
            count++;
            notEmpty.signal();
        } finally { lock.unlock(); }
    }
    static int take() throws InterruptedException {
        lock.lock();
        try {
            while (count == 0) notEmpty.await();
            int v = ring[head];
            head = (head + 1) % ring.length;
            count--;
            notFull.signal();
            return v;
        } finally { lock.unlock(); }
    }

    static void conditions() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<Long>> consumers = new ArrayList<>();
        for (int p = 0; p < 4; p++) {
            final int base = p * 1000;
            pool.execute(() -> { try { for (int i = 1; i <= 1000; i++) put(base + i); } catch (InterruptedException e) { } });
        }
        for (int c = 0; c < 4; c++) consumers.add(pool.submit(() -> { long s = 0; for (int i = 0; i < 1000; i++) s += take(); return s; }));
        long total = 0;
        for (Future<Long> f : consumers) total += f.get();
        System.out.println("Condition ring: " + total + " left " + count);
        lock.lock();
        try {
            long left = notEmpty.awaitNanos(TimeUnit.MILLISECONDS.toNanos(20));
            System.out.println("awaitNanos timed out: " + (left <= 0) + " held " + lock.isHeldByCurrentThread());
            System.out.println("await(time) timed out: " + !notEmpty.await(10, TimeUnit.MILLISECONDS));
        } finally { lock.unlock(); }
        try { notEmpty.signal(); } catch (IllegalMonitorStateException e) { System.out.println("signal without the lock: IllegalMonitorStateException"); }
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
        CountDownLatch never = new CountDownLatch(1);
        System.out.println("latch timeout: " + never.await(10, TimeUnit.MILLISECONDS) + " count " + never.getCount());
    }

    static void priority() {
        PriorityQueue<Integer> pq = new PriorityQueue<>();
        int[] in = { 5, 3, 9, 1, 7, 3, 8, 2, 6, 4, 0 };
        for (int v : in) pq.add(v);
        pq.remove(7);
        StringBuilder sb = new StringBuilder();
        while (!pq.isEmpty()) sb.append(pq.poll()).append(' ');
        System.out.println("PriorityQueue: " + sb.toString().trim());
        PriorityQueue<String> rev = new PriorityQueue<>(4, (x, y) -> y.compareTo(x));
        for (String s : "pear apple fig kiwi banana".split(" ")) rev.offer(s);
        System.out.println("comparator: " + rev.peek() + " size " + rev.size() + " contains fig " + rev.contains("fig"));
        int n = 0;
        for (String s : rev) n += s.length();
        System.out.println("iterated chars: " + n);
    }

    public static void main(String[] args) throws Exception {
        fixed();
        cancel();
        cached();
        limits();
        scheduled();
        completable();
        conditions();
        priority();
    }
}
