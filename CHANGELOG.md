# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[SemVer](https://semver.org/).

## [Unreleased]

### Added
- The class-file reader covers versions 45 to 69 (Java 1.1 to 25): every
  constant-pool tag, BootstrapMethods, NestHost/NestMembers, Record,
  PermittedSubclasses, InnerClasses, EnclosingMethod, Signature, Exceptions,
  ConstantValue, LineNumberTable, and the StackMapTable expanded to full
  frames at absolute offsets. Versions outside 45..69 are rejected.
- `jrecomp scan <jar>`: parses every class (multi-release overlays too),
  decodes every method's code and checks that each stack-map frame lands on
  an instruction; reports versions, features and invokedynamic bootstraps.
  Project Zomboid 42.22: 23,692 classes, 0 errors, v49..v69.
- The toolkit's own scaffold: the layout, [docs/design.md](docs/design.md),
  the roadmap, the class-library rules ([classlib/README.md](classlib/README.md)),
  the runtime's to-do list ([runtime/TODO.md](runtime/TODO.md)), the
  regression rule ([tests/README.md](tests/README.md)) and the MIT license.
- The lifter and core runtime, extracted with their history from
  doomrpgrecomp (source commit `d98d416`). From that history:
  - the class-file parser and the opcode table;
  - the bytecode-to-C translator, with vtable layout and name mangling; all
    383 of Doom RPG's methods compiled clean under MSVC;
  - the runtime core: object model, dispatch, exceptions, Java strings,
    class metadata, java.lang and java.util slices;
  - the whole id/Fountainhead J2ME RPG family, and
    `tools/runtime_baseline.json`, the union of their runtime references.

### Fixed
- From doomrpgrecomp's history: a Doom II RPG load crash in the runtime,
  with more robust crash logging.

### Changed
- README in the house order (Getting Started, Status, Documentation,
  License); this CHANGELOG added; ROADMAP gains an Out of scope section.
