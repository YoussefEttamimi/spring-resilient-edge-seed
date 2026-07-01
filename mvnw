#!/bin/sh
# Maven Wrapper Script — spring-resilient-edge-seed
# Run: chmod +x mvnw  (once after cloning)

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
PROPERTIES_FILE="$SCRIPT_DIR/.mvn/wrapper/maven-wrapper.properties"

if [ ! -f "$PROPERTIES_FILE" ]; then
  echo "ERROR: $PROPERTIES_FILE not found"
  exit 1
fi

DISTRIBUTION_URL=$(grep "^distributionUrl=" "$PROPERTIES_FILE" | sed 's/distributionUrl=//' | tr -d '\r' | tr -d '\n')
MAVEN_BASE_NAME=$(basename "$DISTRIBUTION_URL" .zip)
M2_HOME="${MAVEN_USER_HOME:-$HOME/.m2}"
MAVEN_DISTRIB_DIR="$M2_HOME/wrapper/dists/$MAVEN_BASE_NAME"
MAVEN_HOME="$MAVEN_DISTRIB_DIR/$MAVEN_BASE_NAME"

if [ ! -f "$MAVEN_HOME/bin/mvn" ]; then
  echo "Downloading Maven: $DISTRIBUTION_URL"
  mkdir -p "$MAVEN_DISTRIB_DIR"
  TEMP="$MAVEN_DISTRIB_DIR/_download.zip"

  if command -v curl > /dev/null 2>&1; then
    curl -fsSL -o "$TEMP" "$DISTRIBUTION_URL"
  elif command -v wget > /dev/null 2>&1; then
    wget -q -O "$TEMP" "$DISTRIBUTION_URL"
  else
    echo "ERROR: install curl or wget to download Maven automatically"
    exit 1
  fi

  unzip -q "$TEMP" -d "$MAVEN_DISTRIB_DIR"
  rm -f "$TEMP"

  MAVEN_HOME=$(find "$MAVEN_DISTRIB_DIR" -maxdepth 1 -type d -name "apache-maven-*" | head -1)
  chmod +x "$MAVEN_HOME/bin/mvn"
fi

exec "$MAVEN_HOME/bin/mvn" -f "$SCRIPT_DIR/pom.xml" "$@"
