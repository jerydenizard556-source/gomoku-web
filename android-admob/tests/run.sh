#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
if command -v javac >/dev/null 2>&1; then
  javac --release 17 -d "$out" app/src/main/java/com/flashdengames/adtest/PostMatchAdGate.java tests/PostMatchAdGateTest.java
else
  java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -d "$out" app/src/main/java/com/flashdengames/adtest/PostMatchAdGate.java tests/PostMatchAdGateTest.java
fi
java -cp "$out" PostMatchAdGateTest
