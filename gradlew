#!/bin/sh
set -e

GRADLE_VERSION="8.9"
DIST_DIR="$HOME/.gradle/wrapper/dists/gradle-${GRADLE_VERSION}-bin"
GRADLE_ZIP="$HOME/.gradle/gradle-${GRADLE_VERSION}-bin.zip"

if ! ls -d "${DIST_DIR}"/*/gradle-${GRADLE_VERSION}/bin/gradle >/dev/null 2>&1; then
  mkdir -p "$HOME/.gradle"
  curl -fsSL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o "$GRADLE_ZIP"
  EXTRACTED_ROOT="$HOME/.gradle/wrapper/dists/gradle-${GRADLE_VERSION}-bin/extracted"
  mkdir -p "$EXTRACTED_ROOT"
  unzip -qo "$GRADLE_ZIP" -d "$EXTRACTED_ROOT"
  GRADLE_BIN=$(find "$EXTRACTED_ROOT" -name "gradle" -type f | head -n 1)
  chmod +x "$GRADLE_BIN"
  "$GRADLE_BIN" "$@"
  exit $?
fi

GRADLE_BIN=$(ls -d "${DIST_DIR}"/*/gradle-${GRADLE_VERSION}/bin/gradle | head -n 1)
chmod +x "$GRADLE_BIN"
"$GRADLE_BIN" "$@"
