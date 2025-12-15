#!/usr/bin/env bash
MAVEN_PROJECT_BASEDIR=$(cd "$(dirname "$0")" && pwd)
MAVEN_WRAPPER_DIR="$MAVEN_PROJECT_BASEDIR/.mvn/wrapper"
JAVA_CMD=${JAVA_HOME:+"$JAVA_HOME/bin/java"}
JAVA_CMD=${JAVA_CMD:-java}

if [ ! -f "$MAVEN_WRAPPER_DIR/maven-wrapper.jar" ]; then
  echo "maven-wrapper.jar not found in $MAVEN_WRAPPER_DIR"
  echo "Run '.mvn/wrapper/download-wrapper.ps1' on Windows or download the jar manually."
  exit 1
fi

exec "$JAVA_CMD" -jar "$MAVEN_WRAPPER_DIR/maven-wrapper.jar" "$@"
