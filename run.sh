#!/usr/bin/env bash
# Compiles and runs InsureX (Git Bash / Linux / macOS).
cd "$(dirname "$0")" || exit 1
mkdir -p bin
find src -name "*.java" > sources.txt
# Git Bash on Windows needs ';' as classpath separator, Linux/macOS need ':'
case "$(uname -s)" in
  MINGW*|MSYS*|CYGWIN*) SEP=";" ;;
  *) SEP=":" ;;
esac
javac -d bin -cp "lib/h2.jar" @sources.txt || { rm -f sources.txt; exit 1; }
rm -f sources.txt
java -cp "bin${SEP}lib/h2.jar" com.insurex.Main
