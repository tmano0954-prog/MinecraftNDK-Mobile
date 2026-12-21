#!/usr/bin/env sh
set -e

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
APP_HOME="$SCRIPT_DIR"

# Prefer JAVA_HOME if set, otherwise fall back to java on PATH
if [ -n "$JAVA_HOME" ]; then
  JAVAC_EXE="$JAVA_HOME/bin/java"
else
  JAVAC_EXE="java"
fi

WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$WRAPPER_JAR" ]; then
  echo "Error: $WRAPPER_JAR is missing. Generate the Gradle wrapper locally or via CI." >&2
  exit 1
fi

exec "$JAVAC_EXE" -Xmx1024m -classpath "$WRAPPER_JAR" org.gradle.wrapper.GradleWrapperMain "$@"
