# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[SemVer](https://semver.org/).

## [Unreleased]

### Added
- Executors (#6): `Executor`, `ExecutorService` (with `close()`),
  `AbstractExecutorService`, `ThreadPoolExecutor` (core/max, keep-alive,
  the four rejection policies, shutdown/shutdownNow/awaitTermination),
  `Executors` (fixed, cached, single, scheduled, work-stealing, the
  default thread factory), `ScheduledThreadPoolExecutor` (one-shot, fixed
  rate, fixed delay), `ForkJoinPool` (a plain pool; `commonPool()`),
  `FutureTask`, `CompletableFuture` and `CompletionStage`,
  `CountDownLatch`, `SynchronousQueue`, `Condition` and
  `ReentrantLock.newCondition()`, `PriorityQueue`. tests/: `Pools`.
- java.util.zip (#6): `CRC32`, `Adler32`, `Checksum`, `Inflater` (RFC 1951
  stored, fixed and dynamic Huffman blocks, in the zlib wrapper or raw;
  input in any pieces), `Deflater` (valid deflate made of stored blocks:
  no compression yet), `InflaterInputStream`, `DeflaterOutputStream`,
  `GZIPInputStream`/`GZIPOutputStream`, `CheckedInputStream`, `ZipEntry`,
  `ZipException`, `DataFormatException`. tests/: `Zip`.
- Classlib (#6): `LinkedList`, `ListIterator`, List's sequenced methods,
  `TreeMap`/`TreeSet` with `SortedMap`/`NavigableMap`/`SortedSet`/
  `NavigableSet`, `Comparator` with its combinators, `UUID`, `Scanner`,
  `AbstractMap.SimpleEntry`/`SimpleImmutableEntry`, more of `Collections`
  and `Arrays`; java.io `StringReader`, `BufferedInputStream`,
  `BufferedOutputStream`, `BufferedWriter`, `OutputStreamWriter`,
  `CharArrayWriter`, `UncheckedIOException`, `Reader` as `Readable`;
  java.nio.charset `Charset`, `StandardCharsets` (moved out of the
  runtime), `CharsetEncoder`/`CharsetDecoder` (UTF-8, ISO-8859-1,
  US-ASCII), `CoderResult`, `CodingErrorAction`; java.text `Format`,
  `FieldPosition`, `ParsePosition`, `ParseException`,
  `DateFormatSymbols`, DateFormat's style factories; java.sql `Date`,
  `Time`, `Timestamp`, `DriverPropertyInfo`. tests/: `BufferedIo`,
  `Sequences`.
- Runtime (#6): `Class.cast`, `asSubclass`, `getCanonicalName`,
  `getTypeName`, `getEnclosingClass`, `isAnonymousClass`;
  `Enum.valueOf` over the reflection metadata;
  `String.CASE_INSENSITIVE_ORDER`, `getChars`, `regionMatches`,
  `contentEquals`, `stripLeading`; StringBuilder/StringBuffer
  `append(char[],int,int)`, `replace`, `lastIndexOf`, `ensureCapacity`;
  Character's surrogate helpers; the box constructors;
  `System.getProperty` for `user.language`/`user.country` and a few
  `java.*` keys; `System.load(path)` binds the linked library the file
  names.
- `JVMRECOMP_MISSING=throw` (#6): a missing runtime method throws
  UnsupportedOperationException (and is logged) instead of ending the
  run, so one run of a large program shows several gaps.

### Fixed
- String.format with a width or precision (#6): the digits were read
  through a macro that evaluated `i++` twice, so `%5d` or `%.2f` lost
  their conversion.

### Added
- java.util.regex (#5): our own Pattern and Matcher, a backtracking
  matcher over a parsed tree: classes (ranges, negation, intersection,
  \d \w \s, a few \p{...}), groups (capturing, non-capturing, named),
  lookahead, fixed-width lookbehind, backreferences, greedy/lazy
  quantifiers, anchors and , \Q..\E, flags i m s x and inline ones;
  find/matches/lookingAt, regions, groups by number and name,
  replaceAll/replaceFirst with $n and ${name}, appendReplacement/Tail,
  split, quote. tests/: `Regex` (34 lines, identical to Temurin 25).
- Classlib (#4): `ConcurrentHashMap.newKeySet()` and its `KeySetView`;
  `URI.relativize`, `resolve`, `normalize`.
- Lifted code throws NullPointerException on a field read or write through
  a null reference (#3); `Exceptions` covers fields, array stores and array
  length.
- Classlib (#3): `BigInteger` and `BigDecimal` (construction, comparison,
  conversion, add/subtract/multiply/shift/bit operations), `MessageDigest`
  (MD5, SHA-1, SHA-256, from their specifications), `HexFormat`,
  `EnumSet`, `EnumMap`, `java.net.URL`/`URI`, `ProtectionDomain` and
  `CodeSource`, `java.lang.management` (`ManagementFactory` and its beans,
  answered from what the runtime knows), `Path.of(URI)`, `File.toURI`.
- Runtime (#3): `java.security.SecureRandom` on the OS's entropy
  (BCryptGenRandom, getrandom), `Class.getResource` (no URLs: null),
  `Class.getProtectionDomain`, `Enum.getDeclaringClass`, `String.join` over
  an Iterable, `Integer/Long.rotateRight`, `compareUnsigned`,
  `Character.forDigit`; on Windows `JVMRECOMP_TRACE` prints each throw's
  return addresses as offsets into the executable (symbolize with its PDB).
- tests/: `Digest` and `BigNum`.
- JNI (#2): `runtime/src/jni.c`, a JNIEnv and JavaVM with the JNI
  specification's 235-slot layout (our own `runtime/include/jni/jni.h`, from
  `tools/gen_jni.py`): classes, methods and calls (boxed through the
  reflection invokers), fields, strings, arrays (elements are the array's
  own storage), exceptions, global references, monitors, direct buffer
  addresses, RegisterNatives. A lifted native method binds on first call to
  a RegisterNatives entry or the program's `Java_*` export;
  `System.loadLibrary` runs `JNI_OnLoad_<lib>`. Native instance methods are
  in the dispatch tables.
- Classlib (#2): java.nio buffers (`ByteBuffer` heap and direct, the typed
  buffers and views, `ByteOrder`), java.nio.file (`Path`, `Paths`, `Files`,
  `FileSystems`, the options and exceptions, `FileTime`,
  `BasicFileAttributes`), java.util.stream (eager, list-backed `Stream`,
  `IntStream`/`LongStream`/`DoubleStream`, `Collectors`), `Optional` in
  full, `Collection.stream()`, java.text (`NumberFormat`, `DecimalFormat`,
  `MessageFormat`, `Collator`), java.time (`Instant`, `Duration`,
  `LocalDateTime`, `ZoneId`, `ChronoUnit`, `DateTimeFormatter`), java.sql
  (`DriverManager`, `Driver`, `SQLException` family), `Properties`,
  `LinkedBlockingQueue`/`Deque`, `ConcurrentLinkedDeque`,
  `CopyOnWriteArraySet`, `Semaphore`, `LongAdder`, `DoubleAdder`,
  `ReentrantReadWriteLock`, `InheritableThreadLocal`, an empty
  `ServiceLoader`, `Enumeration`, `AbstractQueue`, `java.awt.Rectangle`.
- Runtime (#2): a closed-world `ClassLoader` (`getClassLoader`,
  `getContextClassLoader`, resources through `j_on_resource`);
  `Runtime.exec` throws `IOException` (no processes); String, the boxes and
  the builders declare their interfaces (Comparable, CharSequence);
  `String(byte[], String)`, `String(String)`; `JVMRECOMP_TRACE` also prints
  the C stack on a crash (glibc).
- Lifter (#2): an external class named like an exception
  (`...Exception`, `...Error`) is laid out and placed in the hierarchy as a
  Throwable, and its constructors set the message and cause.
- tests/: `Nio` and `Jni` (natives in `tests/java/Jni.c`; `run.sh` builds
  them for the reference JVM and links them into the lift).
- The class-file reader covers versions 45 to 69 (Java 1.1 to 25): every
  constant-pool tag, BootstrapMethods, NestHost/NestMembers, Record,
  PermittedSubclasses, InnerClasses, EnclosingMethod, Signature, Exceptions,
  ConstantValue, LineNumberTable, and the StackMapTable expanded to full
  frames at absolute offsets. Versions outside 45..69 are rejected.
- `jrecomp scan <jar>`: parses every class (multi-release overlays too),
  decodes every method's code and checks that each stack-map frame lands on
  an instruction; reports versions, features and invokedynamic bootstraps.
  Project Zomboid 42.22: 23,692 classes, 0 errors, v49..v69.
- The toolkit's own scaffold: the layout, [docs/design.md](docs/design.md),
  the roadmap, the class-library rules ([classlib/README.md](classlib/README.md)),
  the runtime's to-do list ([runtime/TODO.md](runtime/TODO.md)), the
  regression rule ([tests/README.md](tests/README.md)) and the MIT license.
- The lifter and core runtime, extracted with their history from
  doomrpgrecomp (source commit `d98d416`). From that history:
  - the class-file parser and the opcode table;
  - the bytecode-to-C translator, with vtable layout and name mangling; all
    383 of Doom RPG's methods compiled clean under MSVC;
  - the runtime core: object model, dispatch, exceptions, Java strings,
    class metadata, java.lang and java.util slices;
  - the whole id/Fountainhead J2ME RPG family, and
    `tools/runtime_baseline.json`, the union of their runtime references.

- Exceptions: a pending-exception slot per thread, tested after every call
  that can throw (replaces setjmp); handler chains per exception range.
- invokedynamic lowered at lift time: StringConcatFactory, LambdaMetafactory
  (metafactory, altMetafactory with markers, bridges, serializable),
  ObjectMethods (records), SwitchBootstraps typeSwitch/enumSwitch.
- Default methods (most specific wins), itables for lifted interfaces,
  direct calls for private/final targets, inherited field/static resolution.
- Profile hook: `--profile`, `--header`, `--baseline`; host hooks
  `j_on_idle`, `j_on_fatal`, `j_on_resource`, `j_on_property`. The runtime
  no longer includes doomrpg's headers; J2ME is doomrpgrecomp's profile.
- java.lang: boxes, Enum, Record, Objects, the Throwable family, PrintStream,
  Java's Double/Float.toString; weak fallbacks for every runtime symbol a
  lift references; `--main` program entry.
- `tests/`: six Java programs (exceptions, concat, lambdas, records,
  pattern switch, default methods); all match a reference OpenJDK 25.

- jvmrecomp is public; doomrpgrecomp, its first user, takes it as a git
  submodule.

- M1 (first part): `jrecomp reach` (rapid type analysis from entry points,
  and the runtime surface a closure needs) and `translate --only`.
- A conservative mark-sweep garbage collector (`runtime/src/gc.c`); the
  bump arena stays behind `JVM_BUMP_ARENA` for savestate users.
- `classlib/`: our own java.util (HashMap with Java's iteration order,
  LinkedHashMap, ArrayList, ArrayDeque, Arrays, Collections, ...), java.io
  streams, readers, writers and File, atomics, locks, TimeUnit, Calendar,
  Date, TimeZone, Logger, StackTraceElement.
- Runtime: String.format, regexes for split/replaceAll/matches, the exact
  java.util.Random, field metadata and field updaters, array component
  types, an extensible PrintStream, the epoch clock, `JVMRECOMP_TRACE`
  (throw tracing) and `JVMRECOMP_STATS` (heap and GC).
- tests/: `GcStress` (3 million objects); the corpus is 7/7.

- Real threads (#1): `threads.c` runs each started `java.lang.Thread` on
  an OS thread (Win32 or pthreads) with `synchronized` (methods and
  monitorenter/exit), wait/notify/notifyAll, interrupts, join, sleep,
  daemon threads, uncaught-exception handlers and thread names; volatile
  fields read and written through `J_VOL`/`J_VOLS` with a fence after each
  store; thread-safe `<clinit>` (JVMS 5.5). The collector takes a heap lock
  and stops the other threads by suspension (no safepoint polls), scanning
  their stacks, registers and pending exceptions; it calls no malloc or
  free while they are stopped. The runtime's caches (interned strings,
  Class objects, array classes, itables) take a runtime lock. The generated
  `main()` waits for non-daemon threads. Hosts that set `j_on_idle` keep
  the run-inline model (`j_thread_mode`), so doomrpg's games are unchanged.
- The classlib's atomics, field updaters, ReentrantLock, ConcurrentHashMap,
  ConcurrentLinkedQueue and CopyOnWriteArrayList are thread-safe (#1);
  java.util.logging.Level, File.pathSeparator and Collections.EMPTY_* added.
- Reflection (#1): the lifter emits `_reflect.c` (every lifted class by
  name with its flags, `<clinit>`, methods and constructors, each with a
  shared invoker) and field access flags in `_fields.c`; `reflect2.c` adds
  `Class.forName` on the closed world, `getDeclared*`/`get*` for methods,
  fields and constructors, `Method.invoke`, `Constructor.newInstance`,
  `Class.newInstance`, `Field` get/set, `getEnumConstants`, `isEnum`,
  `getModifiers`, and the reflective exceptions.
- VarHandles (#1): the lifter lowers VarHandle's signature-polymorphic
  access methods to `j_vh_addr` plus a typed helper (`varhandle.c`);
  `MethodHandles.lookup()`, `findVarHandle`, `findStaticVarHandle`,
  `arrayElementVarHandle`, the fences.
- For the Project Zomboid server's startup (#1): `java.util.Locale`
  (`locale.c`); `Runtime` shutdown hooks, `availableProcessors`,
  `maxMemory`; `System.setOut/setErr`, properties with `setProperty` and the
  standard keys, `loadLibrary`/`load` logged (no JNI yet) (`system.c`);
  `PrintStream` on a file; `Class.getPackage`; Math/Integer/Long/Float/
  Boolean/Character helpers and `compareTo` on every box (`lang4.c`); the
  classlib's `File` gains mkdirs, delete, rename, listings and times, and
  `FileOutputStream`, `FileWriter`, `FileReader`, `RandomAccessFile`,
  `ThreadLocal`, `SimpleDateFormat` are new (natives in `fileio.c`).
- Lifter fixes (#1): a `getstatic` of a lifted `ConstantValue` field reads
  the constant (it was zero/null: `File.separator` across units); a lifted
  class's native method with no implementation throws
  `UnsatisfiedLinkError` (a weak stub in `_weak.c`) instead of failing to
  link; `I.super.m()` where `I` inherits the default `m` from a
  superinterface.
- tests/: `Threads`, `Concurrent` (with the classlib), `Reflect` and
  `VarHandles`; `Defaults` gains the inherited-default super call.

### Fixed
- A lifted `void` native method with no implementation returned into a
  call through a null function pointer after raising UnsatisfiedLinkError;
  it now returns (#3). This was the Project Zomboid server's crash at exit.
- From doomrpgrecomp's history: a Doom II RPG load crash in the runtime,
  with more robust crash logging.

### Changed
- README in the house order (Getting Started, Status, Documentation,
  License); this CHANGELOG added; ROADMAP gains an Out of scope section.
