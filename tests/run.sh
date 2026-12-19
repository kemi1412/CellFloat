#!/usr/bin/env bash
set -eu
root=$(pwd)
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
if command -v javac >/dev/null; then compiler=(javac --release 8); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8); fi
"${compiler[@]}" -encoding UTF-8 src/WeatherReading.java tests/WeatherReadingTest.java src/ReadingGuide.java tests/ReadingGuideTest.java src/JkIdentity.java tests/JkIdentityTest.java src/AntLogin.java tests/AntLoginTest.java src/JbdAuth.java tests/JbdAuthTest.java tests/BoardMatchesTest.java src/BoardMatches.java tests/PartialBoardTest.java tests/BondFlowTest.java src/BondFlow.java tests/DashPreviewTest.java src/LockOptions.java tests/LockDisplayTest.java tests/ForegroundTest.java src/ForegroundMode.java tests/PermissionTest.java src/PermissionFlow.java tests/ReflowTest.java tests/ClusterTest.java src/Cluster.java src/SpeedDial.java tests/SpeedDialTest.java tests/BoardsTest.java tests/DisplayTest.java src/DashLayout.java src/DisplayPolicy.java src/Marks.java src/SkyLayout.java tests/SkyLayoutTest.java src/Rail.java src/BubbleGrid.java src/FrostBlur.java tests/FrostBlurTest.java tests/OverlayTest.java -d "$build" src/Protocol.java src/BubbleGeometry.java src/RideStats.java tests/GpsRecoveryTest.java tests/RouteReplay.java tests/Test.java tests/GeometryTest.java tests/RideTest.java
(cd "$root/tests/samples" && java -cp "$build" cn.cellfloat.monitor.Test)
java -cp "$build" cn.cellfloat.monitor.GeometryTest
java -cp "$build" cn.cellfloat.monitor.RideTest
java -cp "$build" cn.cellfloat.monitor.GpsRecoveryTest
java -cp "$build" cn.cellfloat.monitor.RouteReplay
java -cp "$build" cn.cellfloat.monitor.BoardsTest
java -cp "$build" cn.cellfloat.monitor.DisplayTest
java -cp "$build" cn.cellfloat.monitor.ClusterTest
java -cp "$build" cn.cellfloat.monitor.SpeedDialTest
java -cp "$build" cn.cellfloat.monitor.ReflowTest
java -cp "$build" cn.cellfloat.monitor.SkyLayoutTest
java -cp "$build" cn.cellfloat.monitor.OverlayTest
java -cp "$build" cn.cellfloat.monitor.FrostBlurTest
java -cp "$build" cn.cellfloat.monitor.PermissionTest
java -cp "$build" cn.cellfloat.monitor.ForegroundTest
java -cp "$build" cn.cellfloat.monitor.LockDisplayTest
java -cp "$build" cn.cellfloat.monitor.DashPreviewTest
java -cp "$build" cn.cellfloat.monitor.BondFlowTest
java -cp "$build" cn.cellfloat.monitor.PartialBoardTest
java -cp "$build" cn.cellfloat.monitor.BoardMatchesTest
java -cp "$build" cn.cellfloat.monitor.AntLoginTest
java -cp "$build" cn.cellfloat.monitor.JbdAuthTest
java -cp "$build" cn.cellfloat.monitor.JkIdentityTest
java -cp "$build" cn.cellfloat.monitor.ReadingGuideTest
java -cp "$build" cn.cellfloat.monitor.WeatherReadingTest
"${compiler[@]}" -encoding UTF-8 -d "$build" -classpath "$build" tests/modes/android/*/*.java tests/modes/ModeTest.java src/Modes.java src/PanelEditor.java
java -cp "$build" cn.cellfloat.monitor.ModeTest
