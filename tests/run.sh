#!/bin/sh
# tests/run.sh -- the Java test corpus: compile each tests/java/*.java with a
# stock javac, run it on a reference JVM for the expected output, lift it with
# jrecomp, build the C with the runtime, run it, and compare stdout and the
# exit status.
#
#   JAVA_HOME=<a clean OpenJDK 25>  tests/run.sh [work-dir] [Test ...]
#
# Never point JAVA_HOME at a game's bundled JRE: the reference is upstream
# OpenJDK. CC defaults to cc. Output goes under work-dir (default work/tests).
# With UPDATE=1 the reference output is also copied to tests/expected/.
set -u
ROOT=$(cd "$(dirname "$0")/.." && pwd)
W=${1:-$ROOT/work/tests}
[ $# -gt 0 ] && shift
CC=${CC:-cc}
PY=${PY:-python3}
: "${JAVA_HOME:?set JAVA_HOME to a clean OpenJDK (javac + java)}"
JAVAC="$JAVA_HOME/bin/javac"
JAVA="$JAVA_HOME/bin/java"

if [ $# -gt 0 ]; then TESTS="$*"; else
  TESTS=$(cd "$ROOT/tests/java" && ls *.java | sed 's/\.java$//')
fi

mkdir -p "$W"
pass=0; fail=0; failed=""
for T in $TESTS; do
  D="$W/$T"
  mkdir -p "$D/classes" "$D/gen"
  if ! "$JAVAC" -d "$D/classes" "$ROOT/tests/java/$T.java" > "$D/javac.log" 2>&1; then
    echo "FAIL $T: javac (see $D/javac.log)"; fail=$((fail+1)); failed="$failed $T"; continue
  fi
  # a test with natives (tests/java/$T.c): a shared library for the
  # reference JVM (its own jni.h), linked into the lifted program (ours)
  NAT=""
  if [ -f "$ROOT/tests/java/$T.c" ]; then
    if ! $CC -shared -fPIC -I "$JAVA_HOME/include" -I "$JAVA_HOME/include/linux" "$ROOT/tests/java/$T.c"          -o "$D/lib$T.so" > "$D/native.log" 2>&1; then
      echo "FAIL $T: natives for the reference (see $D/native.log)"; fail=$((fail+1)); failed="$failed $T"; continue
    fi
    NAT="-I $ROOT/runtime/include/jni $ROOT/tests/java/$T.c -rdynamic -ldl"
  fi
  "$JAVA" -Dstdout.encoding=UTF-8 -Djava.library.path="$D" -cp "$D/classes" "$T" > "$D/expected.out" 2> "$D/expected.err"
  echo $? > "$D/expected.rc"
  if [ "${UPDATE:-0}" = 1 ]; then
    mkdir -p "$ROOT/tests/expected"
    cp "$D/expected.out" "$ROOT/tests/expected/$T.out"
  fi
  if ! "$PY" "$ROOT/tools/jrecomp.py" scan "$D/classes" > "$D/scan.log" 2>&1 && \
     grep -q "errors: [1-9]" "$D/scan.log"; then
    echo "FAIL $T: class reader (see $D/scan.log)"; fail=$((fail+1)); failed="$failed $T"; continue
  fi
  # a test whose first line says "uses classlib" is lifted with our java.*
  CL=""
  if head -1 "$ROOT/tests/java/$T.java" | grep -q "uses classlib"; then
    find "$ROOT/classlib/src" -name '*.java' > "$D/classlib.list"
    if ! "$JAVAC" --patch-module java.base="$ROOT/classlib/src" -d "$D/classlib" @"$D/classlib.list" > "$D/classlib.log" 2>&1; then
      echo "FAIL $T: classlib javac (see $D/classlib.log)"; fail=$((fail+1)); failed="$failed $T"; continue
    fi
    CL="$D/classlib"
  fi
  if ! "$PY" "$ROOT/tools/jrecomp.py" translate "$D/classes" $CL -o "$D/gen" --main "$T" > "$D/lift.log" 2>&1; then
    echo "FAIL $T: lift (see $D/lift.log)"; fail=$((fail+1)); failed="$failed $T"; continue
  fi
  if ! $CC -std=c11 -O1 -pthread -g -fwrapv -fno-strict-aliasing -w -I "$ROOT/runtime/include" -I "$D/gen" \
       "$D"/gen/*.c "$ROOT"/runtime/src/*.c $NAT -lm -lpthread -o "$D/$T.bin" > "$D/cc.log" 2>&1; then
    echo "FAIL $T: C build (see $D/cc.log)"; fail=$((fail+1)); failed="$failed $T"; continue
  fi
  "$D/$T.bin" > "$D/actual.out" 2> "$D/actual.err"
  echo $? > "$D/actual.rc"
  if cmp -s "$D/expected.out" "$D/actual.out" && cmp -s "$D/expected.rc" "$D/actual.rc"; then
    echo "PASS $T ($(wc -l < "$D/expected.out") lines)"; pass=$((pass+1))
  else
    echo "FAIL $T: output differs (rc expected $(cat "$D/expected.rc"), got $(cat "$D/actual.rc"))"
    diff "$D/expected.out" "$D/actual.out" | head -20
    fail=$((fail+1)); failed="$failed $T"
  fi
done
echo "corpus: $pass passed, $fail failed${failed:+ (}${failed# }${failed:+)}"
[ "$fail" = 0 ]
