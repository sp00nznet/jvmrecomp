# classlib

Our own `java.*` / `javax.*`, written only for what lifted programs actually
use (the lifter's reachability report says what that is).

Rules:
- Our own code, MIT.
- Apache-2.0 seeds from **TeaVM** (`classlib`) or **Apache Harmony** are allowed
  where they save time: keep the original licence header, add the project to
  `NOTICE`, and note the source file and version in the commit.
- **No OpenJDK code and nothing GPL (incl. GPLv2+Classpath Exception)**, not even
  "just for reference" copies. A user's own JRE may be recompiled at build
  time as a private debugging oracle; its output never lands in this repo.
