#!/data/data/com.termux/files/usr/bin/bash
# MaYlove Launcher — buat keystore release + build APK + salin ke storage (Termux).
# Pakai key yang SAMA setiap kali agar update tidak konflik.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

KEYSTORE_FILE="$ROOT/maylove-release.jks"
PROPS_FILE="$ROOT/keystore.properties"
ALIAS="maylove"
# Password tetap untuk key ini. Ganti jika mau, lalu simpan di tempat aman.
STORE_PASS="MayLoveRelease2027!"
KEY_PASS="MayLoveRelease2027!"
VALIDITY_DAYS=10000

echo "=== MaYlove release (Termux) ==="
echo "Proyek : $ROOT"

# --- 1. Keystore (sekali saja) ---
if [ -f "$KEYSTORE_FILE" ]; then
  echo "[OK] Keystore sudah ada: $KEYSTORE_FILE"
else
  echo "[*] Membuat keystore baru (sekali saja)..."
  if ! command -v keytool >/dev/null 2>&1; then
    echo "keytool tidak ditemukan. Pasang OpenJDK dulu:"
    echo "  pkg install openjdk-17"
    exit 1
  fi
  keytool -genkeypair \
    -v \
    -keystore "$KEYSTORE_FILE" \
    -storetype JKS \
    -storepass "$STORE_PASS" \
    -keypass "$KEY_PASS" \
    -alias "$ALIAS" \
    -keyalg RSA \
    -keysize 2048 \
    -validity "$VALIDITY_DAYS" \
    -dname "CN=MaYlove Launcher, OU=DeV_MaYLoVE, O=MaYlove, L=Semarang, ST=Central Java, C=ID"
  echo "[OK] Keystore dibuat: $KEYSTORE_FILE"
  echo "    Simpan file + password ini. Hilang = tidak bisa update APK lama."
fi

# --- 2. keystore.properties ---
cat > "$PROPS_FILE" <<EOF
storeFile=maylove-release.jks
storePassword=$STORE_PASS
keyAlias=$ALIAS
keyPassword=$KEY_PASS
EOF
chmod 600 "$PROPS_FILE"
echo "[OK] $PROPS_FILE ditulis (mode 600)"

# --- 3. Build release ---
if [ ! -x "$ROOT/gradlew" ]; then
  chmod +x "$ROOT/gradlew" 2>/dev/null || true
fi

echo "[*] assembleRelease..."
if [ -n "${ANDROID_HOME:-}" ] || [ -n "${ANDROID_SDK_ROOT:-}" ]; then
  :
elif [ -d "$HOME/android-sdk" ]; then
  export ANDROID_HOME="$HOME/android-sdk"
  export ANDROID_SDK_ROOT="$ANDROID_HOME"
elif [ -d "/data/data/com.termux/files/usr/share/android-sdk" ]; then
  export ANDROID_HOME="/data/data/com.termux/files/usr/share/android-sdk"
  export ANDROID_SDK_ROOT="$ANDROID_HOME"
fi

if [ -z "${ANDROID_HOME:-}${ANDROID_SDK_ROOT:-}" ]; then
  echo "ANDROID_HOME belum diset. Contoh Termux:"
  echo "  pkg install android-sdk openjdk-17"
  echo "  export ANDROID_HOME=\$PREFIX/share/android-sdk"
  echo "  yes | sdkmanager --licenses"
  echo "  sdkmanager \"platforms;android-36\" \"build-tools;36.0.0\""
  exit 1
fi

# local.properties untuk Gradle
echo "sdk.dir=$ANDROID_HOME" > "$ROOT/local.properties"

sh "$ROOT/gradlew" :app:assembleRelease --no-daemon

APK="$(find "$ROOT/app/build/outputs/apk/release" -name "*.apk" 2>/dev/null | head -1 || true)"
if [ -z "$APK" ] || [ ! -f "$APK" ]; then
  echo "Gagal: APK release tidak ditemukan."
  exit 1
fi
echo "[OK] APK: $APK"

# --- 4. Salin ke storage umum (siap di-upload / dibagikan) ---
OUT_DIR=""
for d in /sdcard/Download /storage/emulated/0/Download "$HOME/storage/downloads" "$HOME/storage/shared/Download"; do
  if [ -d "$d" ] 2>/dev/null; then
    OUT_DIR="$d"
    break
  fi
done

if [ -n "$OUT_DIR" ]; then
  DEST="$OUT_DIR/MaYloveLauncher-1.6.3-release.apk"
  cp -f "$APK" "$DEST"
  echo "[OK] Disalin ke: $DEST"
else
  DEST="$APK"
  echo "[!] Storage Download tidak terpasang. APK tetap di: $APK"
  echo "    Termux: termux-setup-storage lalu jalankan skrip lagi."
fi

# --- 5. Verifikasi signature ---
if command -v apksigner >/dev/null 2>&1; then
  apksigner verify --print-certs "$DEST" 2>/dev/null || true
elif [ -x "$ANDROID_HOME/build-tools/"*/apksigner ]; then
  "$ANDROID_HOME"/build-tools/*/apksigner verify --print-certs "$DEST" 2>/dev/null || true
fi

# --- 6. Base64 keystore (backup / pindah mesin) ---
B64_FILE="$ROOT/maylove-release.jks.b64"
if command -v base64 >/dev/null 2>&1; then
  base64 -w 0 "$KEYSTORE_FILE" > "$B64_FILE" 2>/dev/null || base64 "$KEYSTORE_FILE" | tr -d '\n' > "$B64_FILE"
  chmod 600 "$B64_FILE"
  if [ -n "${OUT_DIR:-}" ]; then
    cp -f "$B64_FILE" "$OUT_DIR/maylove-release.jks.b64"
    echo "[OK] Base64 keystore: $OUT_DIR/maylove-release.jks.b64"
  else
    echo "[OK] Base64 keystore: $B64_FILE"
  fi
else
  echo "[!] base64 tidak ada. pkg install coreutils"
fi

echo ""
echo "=== Selesai ==="
echo "APK     : $DEST"
echo "Keystore: $KEYSTORE_FILE"
echo "Base64  : $B64_FILE"
echo "Alias   : $ALIAS"
echo ""
echo "Update di HP (tanpa uninstall, jika key sama):"
echo "  pm install -r \"$DEST\""
echo "atau buka file APK dari aplikasi File."
echo ""
echo "Upload (contoh):"
echo "  termux-share \"$DEST\""
echo "  termux-share \"${OUT_DIR:-.}/maylove-release.jks.b64\""
echo "  # scp \"$DEST\" user@server:/path/"
