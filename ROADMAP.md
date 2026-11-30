# Roadmap

## M0 — extracted toolkit (now → 2–3 weeks)
- [x] lifter + core runtime extracted from doomrpgrecomp with history (source commit d98d416)
- [x] split doomrpg/J2ME specifics out of `runtime/` (`doomrpg.h`, `j2me/` includes) into a profile hook (`--profile`, `--header`, `--baseline`; host hooks `j_on_idle/fatal/resource/property`)
- [x] class-file reader for v49–v69: StackMapTable, nest-mates, records, sealed (`jrecomp scan`: all 23,692 classes of Project Zomboid 42.22 parse, v49..v69)
- [x] exception model: pending-exception slot per thread + check after calls (replaces setjmp)
- [x] invokedynamic lowering: string concat, lambdas/LambdaMetafactory (+altMetafactory), records, pattern switch (typeSwitch, enumSwitch): every bootstrap PZ 42.22 uses
- [x] interfaces with default methods; itables
- [x] **doomrpgrecomp switches to jvmrecomp as a dependency**: a git submodule at `third_party/jvmrecomp` (first a vendored pin, while jvmrecomp was private); J2ME's `javax.microedition` stays in doomrpgrecomp as a profile
- [x] doomrpg's six games still boot (tests/README.md): headless on netlab, all six reach their story screens

## M1 — runtime for real programs
- [x] GC: conservative stop-the-world mark-sweep over a page heap (`runtime/src/gc.c`); roots: stack, registers, data/bss, the pending exception
- [x] GC for threads: other threads stopped by suspension and their stacks scanned (no TLABs or safepoints yet; precise later from stack maps)
- [x] threads, monitors, wait/notify, volatile, atomics; thread-safe `<clinit>`
- [x] reflection metadata + `Method.invoke`, closed-world `Class.forName`, fields and constructors (`_reflect.c`, `_fields.c`)
- [x] JNI: `JNIEnv` table, `RegisterNatives`, direct buffers (`runtime/src/jni.c`)
- [ ] `jni64` bridge to natives lifted with pcrecomp native64
- [x] classlib for Kahlua: Project Zomboid's Kahlua runs `stdlib.lua` and a Lua corpus identically to OpenJDK (zomboid-recomp `tools/kahlua`)
- [ ] classlib breadth for the dedicated server (zomboid-recomp M2)
- [x] `jrecomp reach`: closure and runtime surface from entry points; `translate --only` lifts a class list

## Out of scope

- Shipping any lifted program's files (jars, class files) or anything
  generated from them (lifted C, disassembly, symbol maps): each user builds
  from their own copy.
- OpenJDK code, or anything GPL (GPLv2 with the Classpath Exception
  included), in the class library; a user's own JRE may be recompiled only
  as a private debugging oracle, never committed
  ([classlib/README.md](classlib/README.md)).
- GraalVM native-image and ParparVM as dependencies (GPL; reference only,
  [docs/design.md](docs/design.md)).
- Platform APIs that aren't java.* (J2ME's `javax.microedition`, a game's
  natives): they live in the user project as a profile.
