#!/data/data/com.termux/files/usr/bin/sh
# Run with: sh scripts/build-termux.sh [Gradle tasks...]
# Android shared storage is often mounted noexec. Build from Termux's private HOME.
set -eu
SOURCE_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
BUILD_DIR="${MAYLOVE_BUILD_DIR:-$HOME/.maylove-launcher-build}"
mkdir -p "$BUILD_DIR" || {
  echo "Tidak dapat membuat folder build: $BUILD_DIR" >&2
  exit 1
}
# Avoid copying generated output and Gradle caches back into the source tree.
tar -C "$SOURCE_DIR" \
  --exclude='./.git' \
  --exclude='./.gradle' \
  --exclude='./build' \
  --exclude='./app/build' \
  -cf - . | tar -C "$BUILD_DIR" -xf -
chmod 755 "$BUILD_DIR/gradlew" 2>/dev/null || true
cd "$BUILD_DIR"
if [ "$#" -eq 0 ]; then
  set -- :app:assembleDebug
fi
# `sh` works even if ZIP extraction stripped the executable bit from gradlew.
sh ./gradlew --no-daemon --stacktrace "$@"
APK="$BUILD_DIR/app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$APK" ]; then
  DEST="$SOURCE_DIR/app/build/outputs/apk/debug"
  if mkdir -p "$DEST" 2>/dev/null && cp "$APK" "$DEST/app-debug.apk" 2>/dev/null; then
    echo "APK berhasil dibuat: $DEST/app-debug.apk"
  else
    echo "APK berhasil dibuat di penyimpanan privat Termux: $APK"
    echo "Salin dengan: cp '$APK' ~/storage/shared/Download/"
  fi
fi
