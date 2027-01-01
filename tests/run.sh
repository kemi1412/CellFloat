#!/usr/bin/env bash
set -eu
root=$(pwd)
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
if command -v javac >/dev/null; then compiler=(javac --release 8); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8); fi
source kotlin-env.sh
core_kotlin "$build"
cp_path="$build:$stdlib"
"${compiler[@]}" -cp "$cp_path" -encoding UTF-8 src/PalMotion.java tests/PalMotionTest.java src/LyricFiles.java tests/LyricFilesTest.java tests/LyricsTest.java tests/MusicRulesTest.java src/MusicCatalog.java tests/MusicCatalogTest.java src/TrackQuery.java src/AudioBands.java tests/MusicTest.java  src/NavTasks.java tests/NavTasksTest.java src/NavGrant.java tests/NavGrantTest.java src/NavLaunch.java tests/NavLaunchTest.java src/NavSurface.java tests/NavSurfaceTest.java src/NavViewport.java tests/NavViewportTest.java src/MapLayout.java src/MapFrame.java tests/MapLayoutTest.java src/RideGeometry.java tests/RideGeometryTest.java src/RideLight.java tests/RideLightTest.java src/EffectMotion.java tests/EffectMotionTest.java src/TraceData.java tests/TraceTest.java tests/RideMeterTest.java src/ThemeFile.java tests/ThemeFileTest.java src/LayoutDraft.java tests/LayoutDraftTest.java src/ForecastHour.java tests/ForecastTest.java src/WeatherReading.java tests/WeatherReadingTest.java src/ReadingGuide.java tests/ReadingGuideTest.java src/JkIdentity.java tests/JkIdentityTest.java src/AntLogin.java tests/AntLoginTest.java src/JbdRecord.java tests/JbdRecordTest.java src/JbdAuth.java tests/JbdAuthTest.java tests/BoardMatchesTest.java src/BoardMatches.java tests/PartialBoardTest.java tests/BondFlowTest.java src/BondFlow.java tests/DashPreviewTest.java src/LockOptions.java tests/LockDisplayTest.java tests/ForegroundTest.java src/ForegroundMode.java tests/PermissionTest.java src/PermissionFlow.java tests/ReflowTest.java tests/ClusterTest.java src/Cluster.java src/MotionArt.java src/RideSequence.java src/CockpitLights.java src/RimRibbon.java src/CabinGrid.java src/CabinArt.java src/SkyTile.java tests/CabinTest.java src/InkPal.java tests/InkSheet.java tests/InkTest.java tests/RibbonTest.java tests/CockpitTest.java tests/MotionArtTest.java src/LightBand.java tests/LightBandTest.java src/RideSynth.java tests/RideSynthTest.java src/AdaptiveGrid.java tests/AdaptiveGridTest.java src/SpeedDial.java tests/SpeedDialTest.java tests/BoardsTest.java tests/DisplayTest.java src/DashLayout.java tests/DisplayCompatibilityTest.java src/Marks.java src/SkyLayout.java tests/SkyLayoutTest.java src/Rail.java src/BubbleGrid.java src/FrostBlur.java tests/FrostBlurTest.java tests/OverlayTest.java -d "$build" src/Protocol.java src/BubbleGeometry.java src/RideStats.java tests/GpsRecoveryTest.java tests/RouteReplay.java tests/Test.java tests/GeometryTest.java tests/RideTest.java
(cd "$root/tests/samples" && java -cp "$cp_path" cn.cellfloat.monitor.Test)
java -cp "$cp_path" cn.cellfloat.monitor.DisplayCompatibilityTest
"${compiler[@]}" -cp "$cp_path" -d "$build" src/OrbitLayout.java tests/OrbitTest.java
java -cp "$cp_path" cn.cellfloat.monitor.OrbitTest
"${compiler[@]}" -cp "$cp_path" -d "$build" tests/RideSummaryTest.java
java -cp "$cp_path" cn.cellfloat.monitor.RideSummaryTest
"${compiler[@]}" -cp "$cp_path" -d "$build" tests/CompareRide141.java tests/RideRecoveryTest.java
java -cp "$cp_path" cn.cellfloat.monitor.RideRecoveryTest
if [[ -f ../S141/src/RideMeter.java ]]; then
    mkdir -p "$build/original"
    "${compiler[@]}" -d "$build/original" ../S141/src/RideMeter.java tests/CompareRide141.java
    java -cp "$build/original" cn.cellfloat.monitor.CompareRide141 > "$build/old.txt"
    java -cp "$cp_path" cn.cellfloat.monitor.CompareRide141 > "$build/current.txt"
    cmp "$build/old.txt" "$build/current.txt"
    echo 'S141 ride comparison passed'
fi
"${compiler[@]}" -cp "$cp_path" -d "$build" tests/MapGestureTest.java
java -cp "$cp_path" cn.cellfloat.monitor.MapGestureTest
java -cp "$cp_path" cn.cellfloat.monitor.NavViewportTest
java -cp "$cp_path" cn.cellfloat.monitor.NavSurfaceTest
"${compiler[@]}" -cp "$cp_path" -d "$build" src/NavPixels.java tests/NavPixelsTest.java
java -cp "$cp_path" cn.cellfloat.monitor.NavPixelsTest
python3 tests/nav_start.py
"${compiler[@]}" -cp "$cp_path" -d "$build" tests/NavFusionTest.java
java -cp "$cp_path" cn.cellfloat.monitor.NavFusionTest
java -cp "$cp_path" cn.cellfloat.monitor.NavLaunchTest
java -cp "$cp_path" cn.cellfloat.monitor.NavGrantTest
java -cp "$cp_path" cn.cellfloat.monitor.NavTasksTest
java -cp "$cp_path" cn.cellfloat.monitor.PalMotionTest
java -cp "$cp_path" cn.cellfloat.monitor.CabinTest
java -Djava.awt.headless=true -cp "$build" cn.cellfloat.monitor.InkTest
java -cp "$cp_path" cn.cellfloat.monitor.CockpitTest
java -cp "$cp_path" cn.cellfloat.monitor.RibbonTest
java -cp "$cp_path" cn.cellfloat.monitor.MotionArtTest
java -cp "$cp_path" cn.cellfloat.monitor.LightBandTest
java -cp "$cp_path" cn.cellfloat.monitor.RideSynthTest
java -cp "$cp_path" cn.cellfloat.monitor.AdaptiveGridTest
java -cp "$cp_path" cn.cellfloat.monitor.GeometryTest
java -cp "$cp_path" cn.cellfloat.monitor.RideTest
java -cp "$cp_path" cn.cellfloat.monitor.GpsRecoveryTest
java -cp "$cp_path" cn.cellfloat.monitor.RouteReplay
java -cp "$cp_path" cn.cellfloat.monitor.BoardsTest
java -cp "$cp_path" cn.cellfloat.monitor.DisplayTest
java -cp "$cp_path" cn.cellfloat.monitor.ClusterTest
java -cp "$cp_path" cn.cellfloat.monitor.SpeedDialTest
java -cp "$cp_path" cn.cellfloat.monitor.ReflowTest
java -cp "$cp_path" cn.cellfloat.monitor.SkyLayoutTest
java -cp "$cp_path" cn.cellfloat.monitor.OverlayTest
java -cp "$cp_path" cn.cellfloat.monitor.FrostBlurTest
java -cp "$cp_path" cn.cellfloat.monitor.PermissionTest
java -cp "$cp_path" cn.cellfloat.monitor.ForegroundTest
java -cp "$cp_path" cn.cellfloat.monitor.LockDisplayTest
java -cp "$cp_path" cn.cellfloat.monitor.DashPreviewTest
java -cp "$cp_path" cn.cellfloat.monitor.BondFlowTest
java -cp "$cp_path" cn.cellfloat.monitor.PartialBoardTest
java -cp "$cp_path" cn.cellfloat.monitor.BoardMatchesTest
java -cp "$cp_path" cn.cellfloat.monitor.AntLoginTest
java -cp "$cp_path" cn.cellfloat.monitor.JbdAuthTest
java -cp "$cp_path" cn.cellfloat.monitor.JbdRecordTest
java -cp "$cp_path" cn.cellfloat.monitor.JkIdentityTest
java -cp "$cp_path" cn.cellfloat.monitor.ReadingGuideTest
java -cp "$cp_path" cn.cellfloat.monitor.WeatherReadingTest
"${compiler[@]}" -encoding UTF-8 -d "$build" -classpath "$build" tests/modes/android/*/*.java tests/modes/ModeTest.java src/Modes.java src/PanelEditor.java
java -cp "$cp_path" cn.cellfloat.monitor.ModeTest
java -cp "$cp_path" cn.cellfloat.monitor.RideGeometryTest
java -cp "$cp_path" cn.cellfloat.monitor.LyricsTest
java -cp "$cp_path" cn.cellfloat.monitor.MusicTest
java -cp "$cp_path" cn.cellfloat.monitor.MapLayoutTest
java -cp "$cp_path" cn.cellfloat.monitor.MusicCatalogTest
java -cp "$cp_path" cn.cellfloat.monitor.ForecastTest
java -cp "$cp_path" cn.cellfloat.monitor.LayoutDraftTest
java -cp "$cp_path" cn.cellfloat.monitor.ThemeFileTest
java -cp "$cp_path" cn.cellfloat.monitor.RideMeterTest
java -cp "$cp_path" cn.cellfloat.monitor.RideLightTest
java -cp "$cp_path" cn.cellfloat.monitor.MusicRulesTest
java -cp "$cp_path" cn.cellfloat.monitor.TraceTest
java -cp "$cp_path" cn.cellfloat.monitor.EffectMotionTest
java -cp "$cp_path" cn.cellfloat.monitor.LyricFilesTest
# Isolated fake Android classes for the same-task transfer lifecycle.
"${compiler[@]}" -encoding UTF-8 -classpath "$build" -d "$build" src/NavTransfer.java tests/transfer/android/{app,os}/*.java tests/transfer/cn/cellfloat/monitor/Check.java
java -cp "$cp_path" cn.cellfloat.monitor.Check
