# runtime TODO

Present (from doomrpgrecomp): object model, vtable dispatch, type checks,
arrays, setjmp exceptions, JVM integer semantics, strings, class metadata.

Stubs to write:
- **GC** — today a bump arena that never frees (`jvm_core.c`). Plan: conservative mark-sweep, then precise.
- **threads** — `monitorenter/exit` are no-ops; single thread. Need real monitors, wait/notify, per-thread state.
- **exceptions** — move from setjmp frames to a pending-exception slot checked after calls.
- **invokedynamic** — not supported; lowered by the lifter (see docs/design.md).
- **itables** — interfaces dispatch by search; need itables + default methods.
- **reflection** — none; needs metadata tables emitted by the lifter.
- **JNI** — none; needs a `JNIEnv` function table and a loader for lifted natives.
