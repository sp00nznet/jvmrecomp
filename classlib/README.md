# classlib

Our own `java.*` / `javax.*`, written only for what lifted programs actually
use (`jrecomp reach`, and the weak fallbacks that name a missing method when
it is reached).

These are Java sources, compiled with
`javac --patch-module java.base=classlib/src` (so they replace the JDK's
declarations while compiling) and lifted together with the program. The
runtime's C classes (`runtime/src`: Object, String, the boxes, Math, System,
Thread, Throwable, Vector, Random, PrintStream) are not repeated here.
Interfaces declare only the methods we implement; a program calling another
reaches a named weak fallback.

Rules:
- Our own code, MIT.
- Apache-2.0 seeds from **TeaVM** (`classlib`) or **Apache Harmony** are allowed
  where they save time: keep the original licence header, add the project to
  `NOTICE`, and note the source file and version in the commit.
- **No OpenJDK code and nothing GPL (incl. GPLv2+Classpath Exception)**, not even
  "just for reference" copies. A user's own JRE may be recompiled at build
  time as a private debugging oracle; its output never lands in this repo.
