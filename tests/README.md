# tests

Regression rule: **doomrpgrecomp's six games must keep booting** on every
jvmrecomp change that touches `tools/` or `runtime/`. Once doomrpgrecomp
depends on jvmrecomp (ROADMAP M0), a script here builds it against the
working tree and boots each game to its title screen.

Unit tests for the class-file reader and lifter (small hand-written classes,
compiled with a stock javac into `work/`, never committed) go here too.
