#!/bin/sh
# Maven Wrapper auto bootstrap. Needs Java and network only on first execution.
set -eu
MVNW_DIR=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
JAR="$MVNW_DIR/.mvn/wrapper/maven-wrapper.jar"
URL="https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.3.4/maven-wrapper-3.3.4.jar"
if [ ! -s "$JAR" ]; then
  echo "Baixando Maven Wrapper (primeira execução)..." >&2
  if command -v curl >/dev/null 2>&1; then curl -fsSL "$URL" -o "$JAR.tmp";
  elif command -v wget >/dev/null 2>&1; then wget -q "$URL" -O "$JAR.tmp";
  else echo 'Instale curl ou wget para iniciar o Maven Wrapper.' >&2; exit 1; fi
  mv "$JAR.tmp" "$JAR"
fi
if [ -n "${JAVA_HOME:-}" ]; then JAVA="$JAVA_HOME/bin/java"; else JAVA=java; fi
exec "$JAVA" ${MAVEN_OPTS:-} -Dmaven.multiModuleProjectDirectory="$MVNW_DIR" -classpath "$JAR" org.apache.maven.wrapper.MavenWrapperMain "$@"
