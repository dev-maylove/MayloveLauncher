# Animasi Indeks Alfabet (premium)

Satu komponen, `AlphabetIndex` (`launcher/AlphabetIndex.kt`), dipakai di Home dan All Apps.
`AlphabetRail` lama sudah dihapus.

| Efek | Perilaku |
|---|---|
| Gelombang (fisheye) | Huruf dekat jari membesar sampai +90%, bergeser 12dp ke arah daftar, dan berubah pink. Sebaran Gaussian, mengikuti jari dengan pegas. |
| Panel kaca | Saat disentuh, rail menampilkan panel gradien tipis + garis tepi yang muncul dengan pegas dan memudar saat jari dilepas. |
| Cahaya | Lingkaran cahaya pink lembut mengikuti posisi jari di belakang huruf. |
| Bubble | Menempel pada huruf terpilih dengan pegas, muncul dengan pop, sedikit meregang saat mengejar huruf target. |
| Odometer | Huruf di dalam bubble bergulir ke atas/bawah sesuai arah geser. |
| Penanda pasif | Di All Apps, huruf bagian yang sedang terlihat ditandai pink dan sedikit membesar saat daftar di-scroll. |
| Haptik | Hanya saat huruf BERUBAH, mengikuti Settings > Productivity > Allow Haptic Feedback. |

Semua nilai per-frame dibaca di fase draw (`graphicsLayer`, `drawBehind`), sehingga 26 huruf tidak
recompose di setiap frame.

Perilaku:
- **All Apps**: sentuhan pertama menganimasikan scroll ke huruf; geser berikutnya lompat langsung
  (scroll sebelumnya dibatalkan) agar daftar tidak tertinggal di belakang jari.
- **Home**: geser untuk memilih huruf, lepas jari untuk membuka All Apps pada huruf tersebut.
- Slot ★ dihapus: sebelumnya hanya hiasan dan menggeser pemetaan jari ke huruf.

Konstanta penyetelan ada di bagian atas file: `WAVE_SIGMA` (lebar sebaran) dan `WAVE_SCALE` (besar pembesaran).
