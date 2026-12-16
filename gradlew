#!/usr/bin/env sh
# Lightweight Gradle bootstrap for environments where the official wrapper JAR
# cannot be provisioned. It downloads the pinned distribution once and reuses it.
set -eu
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_VERSION=9.9.4
GRADLE_USER_HOME=${GRADLE_USER_HOME:-"$HOME/.gradle"}
DIST_ROOT="$GRADLE_USER_HOME/wrapper/dists/gradle-$GRADLE_VERSION-bin/maylove-bootstrap"
GRADLE_BIN="$DIST_ROOT/gradle-$GRADLE_VERSION/bin/gradle"
if [ ! -x "$GRADLE_BIN" ]; then
  mkdir -p "$DIST_ROOT"
  ZIP="$DIST_ROOT/gradle-$GRADLE_VERSION-bin.zip"
  if [ ! -s "$ZIP" ]; then
    if command -v curl >/dev/null 2>&1; then
      curl -fL --retry 3 --connect-timeout 20 "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip" -o "$ZIP"
    elif command -v wget >/dev/null 2>&1; then
      wget -O "$ZIP" "https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
    else
      echo "Install curl or wget to download Gradle $GRADLE_VERSION." >&2; exit 1
    fi
  fi
  command -v unzip >/dev/null 2>&1 || { echo "Install unzip to extract Gradle." >&2; exit 1; }
  unzip -q -o "$ZIP" -d "$DIST_ROOT"
fi
exec "$GRADLE_BIN" -p "$APP_HOME" "$@"
