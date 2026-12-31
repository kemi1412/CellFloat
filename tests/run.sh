#!/usr/bin/env bash
set -eu
root=$(pwd)
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
if command -v javac >/dev/null; then compiler=(javac --release 8); else compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 8 -target 8); fi
"${compiler[@]}" -encoding UTF-8 src/PalMotion.java tests/PalMotionTest.java src/Lyrics.java src/LyricFiles.java tests/LyricFilesTest.java tests/LyricsTest.java src/MusicRules.java tests/MusicRulesTest.java src/MusicCatalog.java tests/MusicCatalogTest.java src/TrackQuery.java src/AudioBands.java src/MusicSpace.java tests/MusicTest.java src/MapLayout.java src/MapFrame.java tests/MapLayoutTest.java src/RideGeometry.java tests/RideGeometryTest.java src/RideLight.java tests/RideLightTest.java src/EffectMotion.java tests/EffectMotionTest.java src/TraceData.java tests/TraceTest.java src/RideMeter.java tests/RideMeterTest.java src/ThemeFile.java tests/ThemeFileTest.java src/LayoutDraft.java tests/LayoutDraftTest.java src/ForecastHour.java tests/ForecastTest.java src/WeatherReading.java tests/WeatherReadingTest.java src/ReadingGuide.java tests/ReadingGuideTest.java src/JkIdentity.java tests/JkIdentityTest.java src/AntLogin.java tests/AntLoginTest.java src/JbdRecord.java tests/JbdRecordTest.java src/JbdAuth.java tests/JbdAuthTest.java tests/BoardMatchesTest.java src/BoardMatches.java tests/PartialBoardTest.java tests/BondFlowTest.java src/BondFlow.java tests/DashPreviewTest.java src/LockOptions.java tests/LockDisplayTest.java tests/ForegroundTest.java src/ForegroundMode.java tests/PermissionTest.java src/PermissionFlow.java tests/ReflowTest.java tests/ClusterTest.java src/Cluster.java src/MotionArt.java src/RideSequence.java src/CockpitLights.java src/RimRibbon.java src/CabinGrid.java src/CabinArt.java src/SkyTile.java tests/CabinTest.java src/InkPal.java tests/InkSheet.java tests/InkTest.java tests/RibbonTest.java tests/CockpitTest.java tests/MotionArtTest.java src/LightBand.java tests/LightBandTest.java src/RideSynth.java tests/RideSynthTest.java src/AdaptiveGrid.java tests/AdaptiveGridTest.java src/SpeedDial.java tests/SpeedDialTest.java tests/BoardsTest.java tests/DisplayTest.java src/DashLayout.java src/DisplayPolicy.java src/Marks.java src/SkyLayout.java tests/SkyLayoutTest.java src/Rail.java src/BubbleGrid.java src/FrostBlur.java tests/FrostBlurTest.java tests/OverlayTest.java -d "$build" src/Protocol.java src/BubbleGeometry.java src/RideStats.java tests/GpsRecoveryTest.java tests/RouteReplay.java tests/Test.java tests/GeometryTest.java tests/RideTest.java
(cd "$root/tests/samples" && java -cp "$build" cn.cellfloat.monitor.Test)
java -cp "$build" cn.cellfloat.monitor.PalMotionTest
java -cp "$build" cn.cellfloat.monitor.CabinTest
java -Djava.awt.headless=true -cp "$build" cn.cellfloat.monitor.InkTest
java -cp "$build" cn.cellfloat.monitor.CockpitTest
java -cp "$build" cn.cellfloat.monitor.RibbonTest
java -cp "$build" cn.cellfloat.monitor.MotionArtTest
java -cp "$build" cn.cellfloat.monitor.LightBandTest
java -cp "$build" cn.cellfloat.monitor.RideSynthTest
java -cp "$build" cn.cellfloat.monitor.AdaptiveGridTest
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
java -cp "$build" cn.cellfloat.monitor.JbdRecordTest
java -cp "$build" cn.cellfloat.monitor.JkIdentityTest
java -cp "$build" cn.cellfloat.monitor.ReadingGuideTest
java -cp "$build" cn.cellfloat.monitor.WeatherReadingTest
"${compiler[@]}" -encoding UTF-8 -d "$build" -classpath "$build" tests/modes/android/*/*.java tests/modes/ModeTest.java src/Modes.java src/PanelEditor.java
java -cp "$build" cn.cellfloat.monitor.ModeTest
java -cp "$build" cn.cellfloat.monitor.RideGeometryTest
java -cp "$build" cn.cellfloat.monitor.LyricsTest
java -cp "$build" cn.cellfloat.monitor.MusicTest
java -cp "$build" cn.cellfloat.monitor.MapLayoutTest
java -cp "$build" cn.cellfloat.monitor.MusicCatalogTest
java -cp "$build" cn.cellfloat.monitor.ForecastTest
java -cp "$build" cn.cellfloat.monitor.LayoutDraftTest
java -cp "$build" cn.cellfloat.monitor.ThemeFileTest
java -cp "$build" cn.cellfloat.monitor.RideMeterTest
java -cp "$build" cn.cellfloat.monitor.RideLightTest
java -cp "$build" cn.cellfloat.monitor.MusicRulesTest
java -cp "$build" cn.cellfloat.monitor.TraceTest
java -cp "$build" cn.cellfloat.monitor.EffectMotionTest
java -cp "$build" cn.cellfloat.monitor.LyricFilesTest
