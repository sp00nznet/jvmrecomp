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
