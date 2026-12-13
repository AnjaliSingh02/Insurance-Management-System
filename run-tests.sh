#!/usr/bin/env bash
# Compiles main sources + standalone test suite and runs ProjectTestRunner.
cd "$(dirname "$0")" || exit 1
JAVAC="javac"
JAVA="java"
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
  JAVAC="$JAVA_HOME/bin/javac"
  JAVA="$JAVA_HOME/bin/java"
elif [ -d "/c/Program Files/Java" ]; then
  for d in "/c/Program Files/Java"/jdk*; do
    if [ -x "$d/bin/javac.exe" ]; then
      JAVAC="$d/bin/javac.exe"
      JAVA="$d/bin/java.exe"
    fi
  done
fi
mkdir -p bin bin-test
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=";" ;;
  *) SEP=":" ;;
esac
find src -name "*.java" > sources.txt
"$JAVAC" -d bin -cp "lib/h2.jar" @sources.txt || { rm -f sources.txt; exit 1; }
rm -f sources.txt
find test -name "*.java" > test-sources.txt
"$JAVAC" -d bin-test -cp "bin${SEP}lib/h2.jar" @test-sources.txt || { rm -f test-sources.txt; exit 1; }
rm -f test-sources.txt
"$JAVA" -cp "bin${SEP}bin-test${SEP}lib/h2.jar" com.insurex.ProjectTestRunner
