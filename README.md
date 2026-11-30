# jvmrecomp — Static Recompilation of JVM Bytecode

jvmrecomp lifts Java class files to C: a class-file reader and a
bytecode-to-C lifter in Python (`tools/`), a C runtime (`runtime/`) and a
class library of our own (`classlib/`). The lifter and runtime were
extracted, with their history, from
[doomrpgrecomp](https://github.com/sp00nznet/doomrpgrecomp)
(`tools/recompiler` and the core of `runtime/`, source commit `d98d416`),
where they recompiled the id/Fountainhead J2ME RPGs; the J2ME parts stayed
there as a profile.

A shared toolkit, sibling of [pcrecomp](https://github.com/sp00nznet/pcrecomp),
[netrecomp](https://github.com/sp00nznet/netrecomp) and
[swfrecomp](https://github.com/sp00nznet/swfrecomp), and following their
shared house style. Its first user is
[doomrpgrecomp](https://github.com/sp00nznet/doomrpgrecomp) (a git submodule
there, and this toolkit's regression target: its six games must keep booting);
the next is [zomboid-recomp](https://github.com/sp00nznet/zomboid-recomp).

## Getting Started

You need Python 3 (the tools use only the standard library), a C compiler
for the output (the lifted C has been built with MSVC), and **your own** jar
to lift. No program's files are in this repository; keep its jar and the
lifted C in the gitignored `work/` or `gen/`.

The driver:

```
py -3 tools\jrecomp.py info <game.jar>              # parse every class and report
py -3 tools\jrecomp.py info <game.jar> --opcodes    # histogram of the opcodes used
py -3 tools\jrecomp.py info <game.jar> --api        # external classes referenced
py -3 tools\jrecomp.py scan <some.jar> [--json f]    # parse every class: versions, attributes, indy bootstraps
py -3 tools\jrecomp.py translate <jar|dir>... -o <dir> [--main CLASS] [--header H] [--profile P.py] [--baseline J]
py -3 tools\jrecomp.py baseline -o <json> <a.jar> ...  # union of runtime references, for a profile
```

`translate` lifts every class of its inputs into one `.c` per class, a
header, weak fallbacks for runtime symbols, and with `--main` a C `main()`.
Build it with `runtime/src/*.c` and `-I runtime/include`. A profile adds a
platform the runtime doesn't cover: doomrpgrecomp's J2ME profile
(`tools/j2me_profile.py` there) is the example. The Java test corpus is in
[tests/](tests/README.md).

### What's in the repository

| Directory | Contents |
|---|---|
| `tools/` | `classfile.py` (class-file reader, v45-v69), `translate.py` (bytecode → C), `indy.py` (invokedynamic lowering), `layout.py`, `mangle.py`, `opcodes.py`, `scan.py`, `jrecomp.py` (driver) |
| `runtime/` | object model, dispatch, arrays, exceptions (`jvm_core.c`), threads and monitors (`threads.c`), the collector (`gc.c`), reflection (`reflect.c`, `reflect2.c`), Java strings, class metadata, java.lang/java.util slices |
| `classlib/` | empty: our own java.*, see [classlib/README.md](classlib/README.md) |
| `tests/` | the Java corpus (`run.sh`) and the doomrpg regression rule |
| `docs/design.md` | the design |

## Status

**No release yet; M0 done.** Lifts modern class files (v49-v69) with
invokedynamic, default methods and pending-slot exceptions, with real
threads, reflection, VarHandles and JNI; thirteen Java test programs match a reference OpenJDK
(built for Linux and for Windows), and doomrpgrecomp builds on it.

| Part | State |
|---|---|
| Lifter and core runtime | generic; J2ME lives in doomrpgrecomp as a profile (`--profile`) |
| Present in the runtime | object model, dispatch, type checks, arrays, JVM arithmetic semantics, strings, boxes, enums, records, Throwable family, PrintStream, class metadata |
| Class files v49–v69 (StackMapTable, nest-mates, records, sealed) | read by `classfile.py`; `jrecomp scan` parses all 23,692 classes of Project Zomboid 42.22 (v49..v69) |
| invokedynamic (string concat, lambdas, records, pattern switch) | lowered at lift time (`tools/indy.py`): all six bootstraps PZ 42.22 uses |
| Exceptions | pending slot per thread, tested after each call that can throw; no implicit NPE on field access yet |
| GC | conservative stop-the-world mark-sweep over 64 KB pages (`gc.c`); stops every thread (suspension, no safepoint polls) and scans their stacks |
| Threads | OS threads (`threads.c`, Win32 or pthreads): `Thread`, `synchronized` and monitorenter/exit, wait/notify, interrupts, volatile fields, thread-safe `<clinit>`, daemon threads; a cooperative host can keep the old run-inline model (`j_thread_mode`) |
| Interfaces | default methods (most specific wins), itables for lifted interfaces |
| Reflection | generated metadata (`_reflect.c`, `_fields.c`): `Class.forName` on the closed world, declared/public methods, fields and constructors, `Method.invoke`, `Constructor.newInstance`, `Field` get/set, `getEnumConstants`; no annotations or generic signatures |
| JNI | a JNIEnv/JavaVM (all 235 slots laid out, the ones programs use implemented; `runtime/src/jni.c`, our own `runtime/include/jni/jni.h`), native methods bound on first call (RegisterNatives or the program's Java_* exports), JNI_OnLoad_<lib> for statically linked libraries; natives lifted from DLLs aren't hooked up yet |
| Class library | java.lang, String.format, a regex engine, Random and more in C (`runtime/`); java.util collections, java.io, atomics, locks, dates in Java (`classlib/`), compiled with `javac --patch-module` and lifted with the program |
| doomrpgrecomp built on jvmrecomp | yes, as a submodule; its six games boot headless on netlab |

[runtime/TODO.md](runtime/TODO.md) lists what the runtime is missing and
[ROADMAP.md](ROADMAP.md) the order of work.

## Documentation

- [docs/design.md](docs/design.md): the pipeline, the runtime (exceptions, GC, threads, reflection, JNI), the class library, profiles, testing
- [runtime/TODO.md](runtime/TODO.md): what the runtime has and what it lacks
- [classlib/README.md](classlib/README.md): the class-library rules
- [tests/README.md](tests/README.md): the regression rule
- [ROADMAP.md](ROADMAP.md), [CHANGELOG.md](CHANGELOG.md)

## License

MIT for this repository's own code ([LICENSE](LICENSE)). Nothing from
OpenJDK or any GPL project is in this repository. The programs it lifts are
© their owners; none of their files, and nothing generated from them, is in
this repository.
