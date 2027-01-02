#!/data/data/com.termux/files/usr/bin/bash
# Encode / decode maylove-release.jks <-> Base64 (Termux)
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

JKS="${1:-$ROOT/maylove-release.jks}"
B64="${2:-$ROOT/maylove-release.jks.b64}"

usage() {
  echo "Pemakaian:"
  echo "  $0 encode [file.jks] [out.b64]   # default: maylove-release.jks"
  echo "  $0 decode [file.b64] [out.jks]   # default: maylove-release.jks.b64"
  echo ""
  echo "Contoh:"
  echo "  bash scripts/termux-keystore-b64.sh encode"
  echo "  bash scripts/termux-keystore-b64.sh decode"
  exit 1
}

cmd="${1:-}"
case "$cmd" in
  encode)
    SRC="${2:-$ROOT/maylove-release.jks}"
    DST="${3:-$ROOT/maylove-release.jks.b64}"
    if [ ! -f "$SRC" ]; then
      echo "Tidak ditemukan: $SRC"
      echo "Jalankan dulu: bash scripts/termux-release.sh"
      exit 1
    fi
    base64 -w 0 "$SRC" > "$DST" 2>/dev/null || base64 "$SRC" | tr -d '\n' > "$DST"
    chmod 600 "$DST"
    echo "[OK] Encode: $SRC"
    echo "     -> $DST"
    echo "     ukuran: $(wc -c < "$DST") byte"
    # salin ke Download jika ada
    for d in /sdcard/Download /storage/emulated/0/Download "$HOME/storage/downloads"; do
      if [ -d "$d" ] 2>/dev/null; then
        cp -f "$DST" "$d/maylove-release.jks.b64"
        echo "     salinan: $d/maylove-release.jks.b64"
        break
      fi
    done
    ;;
  decode)
    SRC="${2:-$ROOT/maylove-release.jks.b64}"
    DST="${3:-$ROOT/maylove-release.jks}"
    if [ ! -f "$SRC" ]; then
      echo "Tidak ditemukan: $SRC"
      exit 1
    fi
    if [ -f "$DST" ]; then
      echo "[!] $DST sudah ada. Backup dulu jika perlu."
      cp -f "$DST" "${DST}.bak.$(date +%s)"
    fi
    base64 -d "$SRC" > "$DST" 2>/dev/null || base64 -D "$SRC" > "$DST"
    chmod 600 "$DST"
    echo "[OK] Decode: $SRC"
    echo "     -> $DST"
    # pastikan keystore.properties ada
    if [ ! -f "$ROOT/keystore.properties" ]; then
      cat > "$ROOT/keystore.properties" <<EOF
storeFile=maylove-release.jks
storePassword=MayLoveRelease2027!
keyAlias=maylove
keyPassword=MayLoveRelease2027!
EOF
      chmod 600 "$ROOT/keystore.properties"
      echo "[OK] keystore.properties dibuat (password default script)"
    fi
    ;;
  *)
    usage
    ;;
esac
