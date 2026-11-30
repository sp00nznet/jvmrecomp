# jvmrecomp design

From the Project Zomboid survey (zomboid-recomp `docs/survey.md`, §5), which
picked "grow doomrpg's recompiler into a shared toolkit" over GraalVM
native-image / ParparVM (GPL, reference only) and a fork.

## Pipeline
1. **Read** class files (v45–v69): constant pool, attributes, StackMapTable,
   nest-mates, bootstrap methods. (`tools/classfile.py`)
2. **Reachability** over a closed world from the entry points, plus
   reflection/Lua-exposure roots listed by the user project.
3. **Lift** each method: abstract interpretation of the operand stack → typed
   C locals, gotos for control flow. (`tools/translate.py`)
4. **Lower invokedynamic** at lift time: `StringConcatFactory` → direct
   builder calls; `LambdaMetafactory` → a generated class per call site;
   `ObjectMethods` (records) and `SwitchBootstraps` (pattern switch) → plain C.
5. **Emit** class metadata: vtables, itables (default methods), field
   layouts, reflection tables, stack maps for the GC.

## Runtime
- **Exceptions**: pending-exception slot per thread, `if (unlikely(t->exc))
  goto handler` after each call that can throw. Replaces doomrpg's setjmp
  frames (cost per try, locals lost across longjmp, doesn't scale to 264k
  methods or threads). Also gives cheap stack traces and safepoints.
- **GC**: conservative stop-the-world mark-sweep over a page heap, per-thread
  allocation buffers, safepoints at back-edges and calls (Boehm-style, in
  house). Precise later from the lifter's stack maps.
- **Threads** (`threads.c`): an OS thread per started `java.lang.Thread`.
  Objects carry no lock word: a monitor (mutex, condition variable, owner,
  recursion count, a FIFO of waiters) lives in a table keyed by the
  object's address, made on first use; the collector drops the entries of
  dead objects. `synchronized` methods are lifted as a wrapper holding the
  monitor around the body. Volatile fields are read and written through a
  volatile lvalue with a fence after each store. `<clinit>` follows JVMS
  5.5: per-class state; a thread that finds another one initializing waits,
  a recursive request returns. The collector stops the other threads by
  suspending them (SuspendThread on Windows, a signal on POSIX), so lifted
  code has no safepoint polls. A host that runs its program cooperatively
  (doomrpg's J2ME games) keeps Thread.start running `run()` inline
  (`j_thread_mode`, automatic when the host sets `j_on_idle`).
- **Reflection** (`reflect2.c`): the lifter emits `_reflect.c`, every
  lifted class sorted by name with its access flags, `<clinit>` and methods,
  each with an invoker shared by the methods of its shape (unbox the
  `Object[]`, call, box the result); `_fields.c` lists every field.
  `Class.forName` searches the closed world; `Method.invoke` dispatches
  virtually and wraps a throw in `InvocationTargetException`.
- **JNI** (`jni.c`): a `JNIEnv` whose table follows the JNI
  specification's slot order (`tools/gen_jni.py` writes our own
  `runtime/include/jni/jni.h`), so native code compiled against any jni.h
  works. A lifted native method's stub binds on first call: a
  RegisterNatives entry, else the program's own `Java_*` export. Objects
  never move, so references are addresses and array elements are the
  array's own storage. Calls box their arguments and use the reflection
  invokers. Next: a `jni64` bridge calling `Java_*` exports of natives
  lifted with pcrecomp native64.

## Class library
Option (a): our own classlib only, written as used, seeded from Apache-2.0
TeaVM/Harmony with notices. Option (b), recompiling the user's own JRE's
`java.base` at build time, is allowed **only as a debugging oracle**, never
shipped or committed. See `classlib/README.md`.

## Profiles
Platform APIs that aren't java.* (J2ME's `javax.microedition`, a game's
natives) live in the user project as a profile, not here.

## Testing
doomrpgrecomp's six games keep booting; differential runs against a clean
upstream OpenJDK on netlab for larger targets.
