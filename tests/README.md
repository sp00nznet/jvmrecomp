# tests

## The Java corpus

`tests/java/*.java` are small programs of our own, one per feature M0 added:

| Test | Covers |
|---|---|
| `Exceptions` | try/catch/finally, rethrow, causes, propagation through frames, runtime-raised exceptions (`/ by zero`, array bounds, casts, a null receiver, `NumberFormatException`), locals that survive into a handler |
| `Concat` | `StringConcatFactory` concatenation of every type, recipe constants, null, `toString()` overrides, Java's float/double formatting |
| `Lambdas` | `LambdaMetafactory` lambdas and method references of every handle kind, captures, boxing/unboxing, serializable lambdas and bridges (`altMetafactory`), a lambda that throws |
| `Records` | `ObjectMethods` `toString`/`hashCode`/`equals` over every component type, compact constructors, record patterns |
| `Switches` | `SwitchBootstraps.typeSwitch`/`enumSwitch` pattern switches with guards and `null`, classic string and enum switches |
| `GcStress` | 3 million allocations with survivors across collections, checked intact |
| `Defaults` | default methods, the most specific default winning, `I.super.m()`, private and static interface methods, itables |
| `Threads` | synchronized methods (instance, static) and blocks from four threads, a Thread subclass, a wait/notify producer/consumer, a volatile flag, interrupting sleep and wait, timed wait and join, monitor misuse, one `<clinit>` from four racing threads, the collector with four allocating threads, an uncaught exception in a thread, daemon and non-daemon threads at exit |
| `Concurrent` | the classlib's atomics (CAS loops too), ReentrantLock, ConcurrentHashMap and ConcurrentLinkedQueue under four threads (its first line says `uses classlib`, so it is lifted with `classlib/`) |
| `VarHandles` | field, static-field and array-element VarHandles (lowered by the lifter): get/set, compareAndSet, compareAndExchange, getAndAdd, getAndSet, the bitwise forms, an index check, a CAS counter from four threads |
| `Nio` | the classlib's java.nio buffers (heap, direct, byte order, typed views, slices, compact), java.nio.file (Path arithmetic, Files on a scratch folder) and streams (uses the classlib) |
| `Jni` | native methods in C (`tests/java/Jni.c`, built against the reference JDK's jni.h for the reference run and against ours, linked in, for the lift): static and instance natives, strings, arrays, fields, calls back into Java, a native that throws, RegisterNatives from JNI_OnLoad |
| `Digest` | the classlib's MessageDigest (MD5, SHA-1, SHA-256, clone mid-stream) and HexFormat |
| `BigNum` | the classlib's BigInteger (radix parsing, shifts, bits, two's-complement bytes, negatives) and BigDecimal |
| `Regex` | the classlib's java.util.regex: groups (numbered, named), lazy and greedy loops, alternation, backreferences, lookaround, class intersection, flags, regions, replacement and appendReplacement, split, quote, errors |
| `Reflect` | `Class.forName` with `<clinit>`, declared methods, fields and constructors, `Method.invoke` (instance, static, inherited, virtual, boxing, a throw wrapped in InvocationTargetException), `Field` get/set (private, static), `Constructor.newInstance`, `Class.newInstance`, `ClassNotFoundException`, `getEnumConstants`, `Array.newInstance` |
| `Pools` | the classlib's executors: fixed, cached and single pools, a ThreadPoolExecutor at its limits (rejection, caller-runs, shutdownNow), scheduled one-shot, fixed-rate and fixed-delay tasks, FutureTask, CompletableFuture (combine, compose, errors, allOf, timeouts), Condition on ReentrantLock, CountDownLatch, PriorityQueue (uses the classlib) |
| `BufferedIo` | StringReader, the buffered streams and writers, OutputStreamWriter's encodings, CharArrayWriter, PrintWriter on a stream, String.format widths and precisions (uses the classlib) |
| `Sequences` | LinkedList and ListIterator, List's sequenced methods, TreeMap/TreeSet navigation, Collections helpers, Comparator combinators, Enum.valueOf, Charset and its encoders/decoders, the newer String/StringBuilder/Character/Class methods (uses the classlib) |
| `Zip` | the classlib's java.util.zip: CRC32, Adler32, Inflater on zlib (dynamic Huffman, made by zlib -9) and raw deflate, whole and in 7-byte pieces, Deflater/Inflater and stream round trips, GZIP, CheckedInputStream, ZipEntry (uses the classlib) |

`tests/run.sh` compiles each with a stock `javac`, runs it on a reference
JVM for the expected output, lifts it with `jrecomp translate --main`,
builds the C with the runtime, runs it, and compares stdout and the exit
status:

```
JAVA_HOME=<a clean OpenJDK 25> tests/run.sh [work-dir] [Test ...]
```

The reference is a clean upstream OpenJDK (we use Temurin 25 on a netlab
builder), never a game's bundled JRE. `tests/expected/` holds its output for
review; `UPDATE=1` refreshes it. Class files and lifted C stay in the work
directory.

## The regression rule

**doomrpgrecomp's six games must keep booting** on every jvmrecomp change
that touches `tools/` or `runtime/`. doomrpgrecomp has jvmrecomp as a submodule
(`third_party/jvmrecomp`); to test a change, check it out there, build each
game and boot it headless to its title screen (doomrpgrecomp's
`DOOMRPG_DUMPDIR` frame dumps).
