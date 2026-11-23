# jvmrecomp

Static recompilation of JVM bytecode to C: a class-file reader and lifter in
Python (`tools/`), a C runtime (`runtime/`) and our own class library
(`classlib/`). Shared toolkit, in the same house style as pcrecomp, netrecomp
and swfrecomp.

**Status: scaffold.** The lifter and runtime were extracted, with their history,
from [doomrpgrecomp](https://github.com/sp00nznet/doomrpgrecomp)
(`tools/recompiler` and the core of `runtime/`, source commit `d98d416`). They
still carry doomrpg's J2ME assumptions; see [ROADMAP.md](ROADMAP.md).

| dir | contents |
|---|---|
| `tools/` | `classfile.py` (class-file parser), `translate.py` (bytecode → C lifter), `layout.py` (vtables), `mangle.py`, `opcodes.py`, `jrecomp.py` (driver) |
| `runtime/` | object model, dispatch, arrays, exceptions (`jvm_core.c`), Java strings, class metadata, java.lang/java.util slices; `runtime/TODO.md` for what's missing |
| `classlib/` | empty: our own java.*, see [classlib/README.md](classlib/README.md) |
| `tests/` | regression targets |
| `docs/design.md` | the design |

Users: doomrpgrecomp (planned, as its first regression target),
[zomboid-recomp](https://github.com/sp00nznet/zomboid-recomp).

MIT licence. Nothing from OpenJDK or any GPL project is in this repo.
