#!/usr/bin/env bash
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
if command -v javac >/dev/null; then compiler=(javac); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main); fi
"${compiler[@]}" -encoding UTF-8 -d "$out" src/Cluster.java src/DashLayout.java src/Protocol.java tests/ThemeSheet.java
java -Djava.awt.headless=true -cp "$out" cn.cellfloat.monitor.ThemeSheet "${1:-BMS-Float-0.7.0-themes.png}"
