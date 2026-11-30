/* VarHandles: field, static and array-element VarHandles (lowered by the
 * lifter), every access-mode family, and a CAS counter from four threads. */
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

public class VarHandles {
    volatile int count;
    long big;
    String name = "a";
    static long total;
    static final VarHandle COUNT, BIG, NAME, TOTAL, INTS, REFS;
    static {
        try {
            MethodHandles.Lookup l = MethodHandles.lookup();
            COUNT = l.findVarHandle(VarHandles.class, "count", int.class);
            BIG = l.findVarHandle(VarHandles.class, "big", long.class);
            NAME = l.findVarHandle(VarHandles.class, "name", String.class);
            TOTAL = l.findStaticVarHandle(VarHandles.class, "total", long.class);
            INTS = MethodHandles.arrayElementVarHandle(int[].class);
            REFS = MethodHandles.arrayElementVarHandle(Object[].class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    public static void main(String[] args) throws Exception {
        VarHandles v = new VarHandles();
        COUNT.set(v, 5);
        System.out.println("get " + (int) COUNT.get(v) + " volatile " + (int) COUNT.getVolatile(v));
        System.out.println("cas " + COUNT.compareAndSet(v, 5, 6) + " " + COUNT.compareAndSet(v, 5, 7) + " -> " + v.count);
        System.out.println("cax " + (int) COUNT.compareAndExchange(v, 6, 10) + " -> " + v.count);
        System.out.println("getAndAdd " + (int) COUNT.getAndAdd(v, 3) + " -> " + v.count);
        System.out.println("bitwise " + (int) COUNT.getAndBitwiseOr(v, 0x100) + " " + (int) COUNT.getAndBitwiseAnd(v, 0x10f) + " " + (int) COUNT.getAndBitwiseXor(v, 1) + " -> " + v.count);
        BIG.setRelease(v, 1L << 40);
        System.out.println("long " + (long) BIG.getAndSet(v, 7L) + " -> " + v.big);
        System.out.println("ref " + NAME.compareAndSet(v, "a", "b") + " " + (String) NAME.getAndSet(v, "c") + " -> " + v.name);
        TOTAL.set(100L);
        System.out.println("static " + (long) TOTAL.getAndAdd(5L) + " -> " + total);
        int[] ints = new int[4];
        INTS.set(ints, 2, 42);
        System.out.println("array " + (int) INTS.get(ints, 2) + " cas " + INTS.compareAndSet(ints, 2, 42, 43) + " -> " + ints[2]);
        Object[] refs = new Object[2];
        REFS.setVolatile(refs, 1, "x");
        System.out.println("ref array " + refs[1]);
        try { INTS.get(ints, 9); } catch (ArrayIndexOutOfBoundsException e) { System.out.println("index checked"); }

        final VarHandles shared = new VarHandles();
        Thread[] ts = new Thread[4];
        for (int i = 0; i < 4; i++) {
            ts[i] = new Thread(() -> {
                for (int k = 0; k < 50000; k++) {
                    int c;
                    do { c = (int) COUNT.getVolatile(shared); } while (!COUNT.compareAndSet(shared, c, c + 1));
                    TOTAL.getAndAdd(1L);
                }
            });
        }
        for (Thread t : ts) t.start();
        for (Thread t : ts) t.join();
        System.out.println("threads: " + shared.count + " " + total);
    }
}
