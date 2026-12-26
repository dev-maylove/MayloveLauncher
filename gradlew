#!/usr/bin/env sh
# Lightweight, checksum-verified Gradle bootstrap for Termux/Linux/macOS.
set -eu
APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
GRADLE_VERSION=9.9.4
GRADLE_SHA256=b2e9488498a2495d12f499d55c9a16fc48b1961ef051d384e13276e333de9f9b
GRADLE_USER_HOME=${GRADLE_USER_HOME:-"$HOME/.gradle"}
DIST_ROOT="$GRADLE_USER_HOME/wrapper/dists/gradle-$GRADLE_VERSION-bin/maylove-bootstrap"
GRADLE_BIN="$DIST_ROOT/gradle-$GRADLE_VERSION/bin/gradle"
ZIP="$DIST_ROOT/gradle-$GRADLE_VERSION-bin.zip"

verify_sha256() {
  file=$1
  if command -v sha256sum >/dev/null 2>&1; then
    actual=$(sha256sum "$file" | awk '{print $1}')
  elif command -v shasum >/dev/null 2>&1; then
    actual=$(shasum -a 256 "$file" | awk '{print $1}')
  else
    echo "Install coreutils (sha256sum) or perl (shasum) to verify Gradle." >&2
    exit 1
  fi
  [ "$actual" = "$GRADLE_SHA256" ] || {
    echo "Gradle archive checksum mismatch; refusing to execute it." >&2
    rm -f "$file"
    return 1
  }
}

if [ ! -x "$GRADLE_BIN" ]; then
  if ! mkdir -p "$DIST_ROOT"; then
    echo "Cannot write Gradle cache: $DIST_ROOT" >&2
    echo "Set GRADLE_USER_HOME to a writable directory in internal storage, e.g.:" >&2
    echo "  export GRADLE_USER_HOME=\"\$HOME/.gradle\"" >&2
    exit 1
  fi
  if [ -s "$ZIP" ]; then
    if ! verify_sha256 "$ZIP"; then rm -f "$ZIP"; fi
  fi
  if [ ! -s "$ZIP" ]; then
    TMP_ZIP="$ZIP.download"
    rm -f "$TMP_ZIP"
    URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
    if command -v curl >/dev/null 2>&1; then
      curl -fL --retry 3 --connect-timeout 20 "$URL" -o "$TMP_ZIP"
    elif command -v wget >/dev/null 2>&1; then
      wget -O "$TMP_ZIP" "$URL"
    else
      echo "Install curl or wget to download Gradle $GRADLE_VERSION." >&2; exit 1
    fi
    if ! verify_sha256 "$TMP_ZIP"; then
      rm -f "$TMP_ZIP"
      exit 1
    fi
    mv "$TMP_ZIP" "$ZIP"
  fi
  command -v unzip >/dev/null 2>&1 || { echo "Install unzip to extract Gradle." >&2; exit 1; }
  unzip -q -o "$ZIP" -d "$DIST_ROOT"
fi
[ -x "$GRADLE_BIN" ] || { echo "Gradle extraction failed: $GRADLE_BIN not found." >&2; exit 1; }
# Invoke from the private Gradle cache. This avoids trying to execute a Gradle
# distribution from shared Android storage, which is commonly mounted noexec.
if [ ! -x "$GRADLE_BIN" ]; then
  chmod 755 "$GRADLE_BIN" 2>/dev/null || {
    echo "Gradle binary is not executable: $GRADLE_BIN" >&2
    echo "Move GRADLE_USER_HOME to writable internal storage and retry." >&2
    exit 1
  }
fi
exec "$GRADLE_BIN" -p "$APP_HOME" "$@"
