# jvmrecomp — Static Recompilation of JVM Bytecode

jvmrecomp lifts Java class files to C: a class-file reader and a
bytecode-to-C lifter in Python (`tools/`), a C runtime (`runtime/`) and a
class library of our own (`classlib/`). The lifter and runtime were
extracted, with their history, from
[doomrpgrecomp](https://github.com/sp00nznet/doomrpgrecomp)
(`tools/recompiler` and the core of `runtime/`, source commit `d98d416`),
where they recompile the id/Fountainhead J2ME RPGs, and they still carry
doomrpg's J2ME assumptions.

A shared toolkit, sibling of [pcrecomp](https://github.com/sp00nznet/pcrecomp),
[netrecomp](https://github.com/sp00nznet/netrecomp) and
[swfrecomp](https://github.com/sp00nznet/swfrecomp), and following their
shared house style. Its users: doomrpgrecomp (planned, as its first
regression target) and [zomboid-recomp](https://github.com/sp00nznet/zomboid-recomp).

## Getting Started

You need Python 3 (the tools use only the standard library), a C compiler
for the output (the lifted C has been built with MSVC), and **your own** jar
to lift. No program's files are in this repository; keep its jar and the
lifted C in the gitignored `work/` or `gen/`.

The driver is still doomrpgrecomp's:

```
py -3 tools\jrecomp.py info <game.jar>              # parse every class and report
py -3 tools\jrecomp.py info <game.jar> --opcodes    # histogram of the opcodes used
py -3 tools\jrecomp.py info <game.jar> --api        # external classes referenced
py -3 tools\jrecomp.py scan <some.jar> [--json f]    # parse every class: versions, attributes, indy bootstraps
py -3 tools\jrecomp.py translate <game.jar> -o <dir> [--screen WxH] [--name NAME] [--entry CLASS]
py -3 tools\jrecomp.py baseline <a.jar> <b.jar> ... # rebuild tools/runtime_baseline.json
```

`translate` emits C for a J2ME MIDlet (`--entry` defaults to the one named in
`MANIFEST.MF`). Building that C into a program needs the J2ME profile
(`javax.microedition`), which lives in doomrpgrecomp.

### What's in the repository

| Directory | Contents |
|---|---|
| `tools/` | `classfile.py` (class-file parser), `translate.py` (bytecode → C lifter), `layout.py` (vtables), `mangle.py`, `opcodes.py`, `jrecomp.py` (driver) |
| `runtime/` | object model, dispatch, arrays, exceptions (`jvm_core.c`), Java strings, class metadata, java.lang/java.util slices |
| `classlib/` | empty: our own java.*, see [classlib/README.md](classlib/README.md) |
| `tests/` | regression targets |
| `docs/design.md` | the design |

## Status

**No release yet; scaffold.** The lifter and core runtime are extracted from
doomrpgrecomp and not yet generalized beyond its J2ME games.

| Part | State |
|---|---|
| Lifter and core runtime | extracted from doomrpgrecomp with history; still J2ME-shaped (`doomrpg.h` and `j2me/` includes in `runtime/`) |
| Present in the runtime | object model, vtable dispatch, type checks, arrays, setjmp exceptions, JVM integer semantics, strings, class metadata |
| Class files v49–v69 (StackMapTable, nest-mates, records, sealed) | read by `classfile.py`; `jrecomp scan` parses all 23,692 classes of Project Zomboid 42.22 (v49..v69) |
| invokedynamic (string concat, lambdas, records, pattern switch) | not supported |
| Exceptions | setjmp frames; the pending-exception slot per thread is not written yet |
| GC | a bump arena that never frees |
| Threads | single thread; `monitorenter`/`monitorexit` are no-ops |
| Interfaces | dispatch by search; no itables or default methods |
| Reflection, JNI | none |
| Class library | empty |
| doomrpgrecomp built on jvmrecomp | not yet; doomrpgrecomp is left untouched until then |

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
