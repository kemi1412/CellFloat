#!/usr/bin/env bash
# Source from project root; allow a Gradle distribution or a standalone Kotlin CLI.
if [[ -z ${KOTLIN_LIB:-} ]]; then
  for lib in "${GRADLE_HOME:-}/lib" "${GRADLE_USER_HOME:-$HOME/.gradle}"/wrapper/dists/gradle-8.10.2-*/*/gradle-8.10.2/lib; do
    if [[ -f $lib/kotlin-compiler-embeddable-1.9.24.jar ]]; then KOTLIN_LIB=$lib; break; fi
  done
fi
if [[ -n ${KOTLIN_LIB:-} ]]; then
  kc=(java -Xmx512m -cp "$KOTLIN_LIB/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler)
  stdlib=$KOTLIN_LIB/kotlin-stdlib-1.9.24.jar
else
  command -v kotlinc >/dev/null || { echo 'Install Kotlin 1.9.24 or set GRADLE_HOME to Gradle 8.10.2' >&2; exit 1; }
  kc=(kotlinc)
  stdlib=$(dirname "$(realpath "$(command -v kotlinc)")")/../lib/kotlin-stdlib.jar
fi
[[ -s $stdlib ]] || exit 1
core_kotlin(){
  "${kc[@]}" -jvm-target 1.8 -no-stdlib -no-reflect -classpath "$stdlib" -d "$1" src/*.kt src/{Cluster,SkyLayout,MusicCatalog,Protocol,DashLayout}.java
}
