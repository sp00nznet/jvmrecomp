/* Threads: real threads, monitors, wait/notify, volatile, interrupts, class
 * init from several threads, and the collector stopping running threads.
 * Prints only what is deterministic. */
public class Threads {
    static int counter;
    static long staticCounter;
    static final Object LOCK = new Object();

    synchronized void bump() { counter++; }
    static synchronized void bumpStatic() { staticCounter++; }

    static volatile boolean stop;

    /* a bounded buffer on wait/notify */
    static final class Buffer {
        private final int[] items = new int[4];
        private int head, count;
        synchronized void put(int v) throws InterruptedException {
            while (count == items.length) wait();
            items[(head + count) % items.length] = v;
            count++;
            notifyAll();
        }
        synchronized int take() throws InterruptedException {
            while (count == 0) wait();
            int v = items[head];
            head = (head + 1) % items.length;
            count--;
            notifyAll();
            return v;
        }
    }

    static final class Slow {
        static final int VALUE;
        static int inits;
        static {
            inits++;
            try { Thread.sleep(50); } catch (InterruptedException e) { }
            VALUE = 42;
        }
    }

    static final class Node {
        final int v; final Node next;
        Node(int v, Node next) { this.v = v; this.next = next; }
    }

    static final class Worker extends Thread {
        long sum;
        Worker(String name) { super(name); }
        public void run() {
            for (int i = 1; i <= 1000; i++) sum += i;
        }
    }

    static void join(Thread t) {
        try { t.join(); } catch (InterruptedException e) { throw new RuntimeException(e); }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("main is " + Thread.currentThread().getName());

        // synchronized methods (instance and static) and blocks
        final Threads shared = new Threads();
        final long[] blockCount = new long[1];
        Thread[] ts = new Thread[4];
        for (int i = 0; i < ts.length; i++) {
            ts[i] = new Thread(() -> {
                for (int k = 0; k < 100000; k++) {
                    shared.bump();
                    bumpStatic();
                    synchronized (LOCK) { blockCount[0]++; }
                }
            });
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) join(t);
        System.out.println("synchronized: " + counter + " " + staticCounter + " " + blockCount[0]);
        System.out.println("default names: " + ts[0].getName() + " " + ts[3].getName());

        // a Thread subclass with a name
        Worker w = new Worker("worker-1");
        w.start();
        join(w);
        System.out.println(w.getName() + " sum " + w.sum + " alive " + w.isAlive());

        // wait/notify: 2 producers, 2 consumers, a 4-slot buffer
        final Buffer buf = new Buffer();
        final long[] taken = new long[2];
        Thread[] prod = new Thread[2], cons = new Thread[2];
        for (int p = 0; p < 2; p++) {
            final int base = p * 100000;
            prod[p] = new Thread(() -> {
                try { for (int i = 1; i <= 20000; i++) buf.put(base + i); }
                catch (InterruptedException e) { }
            });
        }
        for (int c = 0; c < 2; c++) {
            final int me = c;
            cons[c] = new Thread(() -> {
                try { for (int i = 0; i < 20000; i++) taken[me] += buf.take(); }
                catch (InterruptedException e) { }
            });
        }
        for (Thread t : cons) t.start();
        for (Thread t : prod) t.start();
        for (Thread t : prod) join(t);
        for (Thread t : cons) join(t);
        System.out.println("producer/consumer total " + (taken[0] + taken[1]));

        // a volatile flag ends a spinning thread
        final long[] spins = new long[1];
        Thread spinner = new Thread(() -> { long n = 0; while (!stop) n++; spins[0] = n; });
        spinner.start();
        Thread.sleep(20);
        stop = true;
        join(spinner);
        System.out.println("spinner stopped " + (spins[0] > 0));

        // interrupting a sleeping thread
        final String[] seen = new String[1];
        Thread sleeper = new Thread(() -> {
            try { Thread.sleep(10000); seen[0] = "slept"; }
            catch (InterruptedException e) {
                seen[0] = "interrupted, flag " + Thread.currentThread().isInterrupted();
            }
        });
        sleeper.start();
        Thread.sleep(20);
        sleeper.interrupt();
        join(sleeper);
        System.out.println("sleeper " + seen[0]);

        // interrupting a waiting thread
        final Object mon = new Object();
        Thread waiter = new Thread(() -> {
            synchronized (mon) {
                try { mon.wait(); seen[0] = "woke"; }
                catch (InterruptedException e) { seen[0] = "wait interrupted"; }
            }
        });
        waiter.start();
        Thread.sleep(20);
        waiter.interrupt();
        join(waiter);
        System.out.println("waiter " + seen[0]);

        // timed wait and join
        long t0 = System.currentTimeMillis();
        synchronized (mon) { mon.wait(30); }
        System.out.println("timed wait returned " + (System.currentTimeMillis() - t0 >= 25));
        Thread longOne = new Thread(() -> { try { Thread.sleep(300); } catch (InterruptedException e) { } });
        longOne.start();
        longOne.join(20);
        System.out.println("join(20) still alive " + longOne.isAlive());
        join(longOne);
        System.out.println("after join alive " + longOne.isAlive());

        // monitor misuse
        try { mon.notify(); } catch (IllegalMonitorStateException e) { System.out.println("notify without the lock: IllegalMonitorStateException"); }
        try { new Thread(() -> { }).setPriority(11); } catch (IllegalArgumentException e) { System.out.println("bad priority rejected"); }
        Thread twice = new Thread(() -> { });
        twice.start();
        try { twice.start(); } catch (IllegalThreadStateException e) { System.out.println("second start rejected"); }
        join(twice);

        // class initialization from four threads at once: one <clinit>, all see it
        final int[] vals = new int[4];
        Thread[] inits = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int me = i;
            inits[i] = new Thread(() -> vals[me] = Slow.VALUE);
        }
        for (Thread t : inits) t.start();
        for (Thread t : inits) join(t);
        System.out.println("clinit once: inits " + Slow.inits + " values " + vals[0] + vals[1] + vals[2] + vals[3]);

        // the collector with four allocating threads: survivors stay intact
        final boolean[] ok = new boolean[4];
        Thread[] gcs = new Thread[4];
        for (int i = 0; i < 4; i++) {
            final int me = i;
            gcs[i] = new Thread(() -> {
                Node keep = null;
                boolean good = true;
                for (int round = 0; round < 250; round++) {
                    Node garbage = null;
                    for (int k = 0; k < 20000; k++) garbage = new Node(k, garbage);
                    keep = new Node(round, keep);
                    int expect = round;
                    for (Node n = keep; n != null; n = n.next) if (n.v != expect--) good = false;
                    int len = 0;
                    for (Node n = garbage; n != null; n = n.next) len++;
                    if (len != 20000) good = false;
                }
                ok[me] = good;
            });
        }
        for (Thread t : gcs) t.start();
        for (Thread t : gcs) join(t);
        System.out.println("gc with threads: " + ok[0] + " " + ok[1] + " " + ok[2] + " " + ok[3]);

        // an uncaught exception ends its thread only
        Thread thrower = new Thread(() -> { throw new IllegalStateException("boom"); }, "thrower");
        thrower.start();
        join(thrower);
        System.out.println("after uncaught: alive " + thrower.isAlive());

        // a daemon thread doesn't keep the program alive; a non-daemon one does
        Thread daemon = new Thread(() -> { try { Thread.sleep(100000); } catch (InterruptedException e) { } });
        daemon.setDaemon(true);
        daemon.start();
        Thread late = new Thread(() -> {
            try { Thread.sleep(50); } catch (InterruptedException e) { }
            System.out.println("late thread done");
        });
        late.start();
        System.out.println("main returns");
    }
}
