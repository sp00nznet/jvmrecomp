/* uses classlib -- Concurrent: the classlib's atomics, ReentrantLock and
 * concurrent collections under four threads. */
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

public class Concurrent {
    static int locked;

    static void runAll(Runnable r) throws InterruptedException {
        Thread[] ts = new Thread[4];
        for (int i = 0; i < 4; i++) ts[i] = new Thread(r);
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
    }

    public static void main(String[] args) throws Exception {
        final AtomicInteger ai = new AtomicInteger();
        final AtomicLong al = new AtomicLong();
        runAll(() -> { for (int i = 0; i < 50000; i++) { ai.incrementAndGet(); al.addAndGet(2); } });
        System.out.println("atomics: " + ai.get() + " " + al.get());

        final AtomicInteger cas = new AtomicInteger();
        runAll(() -> {
            for (int i = 0; i < 20000; i++) {
                int v;
                do { v = cas.get(); } while (!cas.compareAndSet(v, v + 1));
            }
        });
        System.out.println("cas loop: " + cas.get());

        final AtomicBoolean once = new AtomicBoolean();
        final AtomicInteger winners = new AtomicInteger();
        runAll(() -> { if (once.compareAndSet(false, true)) winners.incrementAndGet(); });
        System.out.println("one winner: " + winners.get());

        final AtomicReference<String> ref = new AtomicReference<>("a");
        System.out.println("ref: " + ref.getAndSet("b") + ref.get() + " " + ref.compareAndSet("x", "c") + " " + ref.compareAndSet("b", "c") + ref.get());

        final ReentrantLock lock = new ReentrantLock();
        runAll(() -> {
            for (int i = 0; i < 20000; i++) {
                lock.lock();
                try { lock.lock(); locked++; lock.unlock(); } finally { lock.unlock(); }
            }
        });
        System.out.println("ReentrantLock: " + locked + " locked " + lock.isLocked());

        final ConcurrentHashMap<Integer, Integer> map = new ConcurrentHashMap<>();
        final AtomicInteger next = new AtomicInteger();
        runAll(() -> {
            int me = next.getAndIncrement();
            for (int i = 0; i < 5000; i++) map.put(me * 5000 + i, i);
            for (int i = 0; i < 5000; i++) map.putIfAbsent(i, -1);
        });
        long sum = 0;
        for (int i = 0; i < 20000; i++) sum += map.get(i);
        System.out.println("ConcurrentHashMap: " + map.size() + " " + sum);

        final ConcurrentLinkedQueue<Integer> q = new ConcurrentLinkedQueue<>();
        runAll(() -> { for (int i = 0; i < 10000; i++) q.offer(i); });
        long qs = 0;
        Integer x;
        while ((x = q.poll()) != null) qs += x;
        System.out.println("ConcurrentLinkedQueue: " + qs + " empty " + q.isEmpty());
    }
}
