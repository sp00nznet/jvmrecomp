# runtime TODO

Present: object model, dispatch (plus default methods and itables), type
checks, arrays, pending-slot exceptions, JVM arithmetic semantics, strings,
boxes, enums, records, the Throwable family, PrintStream, class metadata,
a conservative mark-sweep GC, OS threads with monitors, wait/notify and
thread-safe class init, reflection over generated metadata.

Stubs to write:
- **GC** — conservative and stop-the-world; one heap lock (no per-thread allocation buffers), no finalizers or weak references. Precise from the lifter's stack maps later.
- **threads** — monitors live in an address-keyed table (one table lock); interrupting `wait()` takes up to 100 ms; priorities aren't passed to the OS; no `LockSupport`, executors or `Condition` yet (classlib).
- **atomics** — the classlib's atomics and the field updaters hold a monitor or the runtime lock per read-modify-write; CPU atomics when profiling asks.
- **exceptions** — no implicit NullPointerException on getfield/putfield; no stack traces.
- **virtual calls** — still a search per call (j_vfind); vtables or call-site caches when profiling asks.
- **itables** — built on first use under the runtime lock (every lookup takes it); per-class tables from the lifter when profiling asks.
- **savestates** (doomrpgrecomp) — the runtime's lazily made objects (box caches, Class objects) aren't in a profile's snapshot yet.
- **reflection** — no annotations, generic signatures, `Proxy`, `MethodHandles` or `ServiceLoader`; `setAccessible` is a no-op; only lifted classes have members.
- **JNI** — natives linked from source work (jni.c); no loader for natives lifted from DLLs yet (pcrecomp native64), no local-reference frames, weak globals are strong, DefineClass/ToReflected*/GetModule abort; calls into runtime (not lifted) methods take integer/reference arguments only.
