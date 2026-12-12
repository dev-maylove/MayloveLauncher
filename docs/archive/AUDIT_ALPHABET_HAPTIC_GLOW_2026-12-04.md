> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Audit pass — Spring perf, haptic pattern, glow bloom (4 Des 2026)

## Permintaan
1. Optimasi performance animasi spring  
2. Integrasi haptic feedback pattern  
3. Tambah glow bloom pada huruf  

## Perubahan

### Spring performance
- Spec spring di-`remember` sekali (pop / track / glow).
- Posisi bubble & intensitas glow: `Animatable` tunggal + `LaunchedEffect`, bukan `animate*AsState` per frame untuk tracking.
- Huruf non-aktif settle dengan `tween(90)`; hanya huruf aktif memakai pop spring.
- `rememberUpdatedState(onLetter)` agar `pointerInput` tidak restart berlebihan.
- Glow digambar di `drawBehind` dan di-skip jika progress ≤ 0.01.

### Haptic pattern
| Event | Preferensi framework | Fallback vibrator |
|---|---|---|
| Drag start | GESTURE_START (API 30+) / VIRTUAL_KEY | EFFECT_TICK |
| Scrub (huruf berubah) | CLOCK_TICK | EFFECT_TICK |
| Tap select | CONTEXT_CLICK / KEYBOARD_TAP | EFFECT_CLICK |
| Drag end | GESTURE_END (API 30+) / VIRTUAL_KEY | EFFECT_TICK |

- Haptic hanya saat huruf **berganti** saat scrub (dedupe).
- Izin `VIBRATE` ditambahkan di manifest untuk jalur fallback.

### Glow bloom
- Huruf aktif: radial bloom lebar + core pink (`Brush.radialGradient`).
- Bubble: bloom luar + mid hot glow + shadow elevasi yang ikut `glowProgress`.

## File
- `HomeScreen.kt`
- `AndroidManifest.xml` (+ `VIBRATE`)
- `docs/ALPHABET_ANIMATIONS.md`

## Validasi
- Balance brace OK; signature `AlphabetRail` tetap kompatibel dengan All Apps.
- Build Gradle penuh tidak dijalankan di lingkungan ini.
