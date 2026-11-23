# Roadmap

## M0 — extracted toolkit (now → 2–3 weeks)
- [x] lifter + core runtime extracted from doomrpgrecomp with history (source commit d98d416)
- [ ] split doomrpg/J2ME specifics out of `runtime/` (`doomrpg.h`, `j2me/` includes) into a profile hook
- [ ] class-file reader for v49–v69: StackMapTable, nest-mates, records, sealed
- [ ] exception model: pending-exception slot per thread + check after calls (replaces setjmp)
- [ ] invokedynamic lowering: string concat, lambdas/LambdaMetafactory, records, pattern switch
- [ ] interfaces with default methods; itables
- [ ] **doomrpgrecomp switches to jvmrecomp as a dependency** (submodule or vendored pin); J2ME's `javax.microedition` stays in doomrpgrecomp as a profile. Until then doomrpgrecomp is left untouched.
- [ ] doomrpg's six games still boot (tests/README.md)

## M1 — runtime for real programs
- [ ] GC: conservative stop-the-world mark-sweep, page heap, TLABs, safepoints at back-edges/calls; precise later from stack maps
- [ ] threads, monitors, wait/notify, volatile, atomics; thread-safe `<clinit>`
- [ ] reflection metadata + `Method.invoke`, closed-world `Class.forName`
- [ ] JNI: `JNIEnv` table, `RegisterNatives`, direct buffers, `jni64` bridge to pcrecomp native64 lifts
- [ ] classlib breadth driven by zomboid-recomp (Kahlua first)
