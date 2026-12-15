#!/usr/bin/env bash
set -eu
root=$(pwd)
build=$(mktemp -d)
javac -encoding UTF-8 --release 8 -d "$build" src/Protocol.java src/BubbleGeometry.java src/RideStats.java tests/Test.java tests/GeometryTest.java tests/RideTest.java
(cd "$root/tests/samples" && java -cp "$build" cn.cellfloat.monitor.Test)
java -cp "$build" cn.cellfloat.monitor.GeometryTest
java -cp "$build" cn.cellfloat.monitor.RideTest
