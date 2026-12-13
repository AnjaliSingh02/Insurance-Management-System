#!/usr/bin/env bash
# Compiles and runs InsureX (Git Bash / Linux / macOS).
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
mkdir -p bin
find src -name "*.java" > sources.txt
# Git Bash on Windows needs ';' as classpath separator, Linux/macOS need ':'
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=";" ;;
  *) SEP=":" ;;
esac
"$JAVAC" -d bin -cp "lib/h2.jar" @sources.txt || { rm -f sources.txt; exit 1; }
rm -f sources.txt
"$JAVA" -cp "bin${SEP}lib/h2.jar" com.insurex.Main
