# Animasi Indeks Alfabet (premium)

Komponen `AlphabetIndex` (`launcher/AlphabetIndex.kt`) dipakai sebagai rail kiri pada App Drawer. Pengguna menyentuh atau menggeser huruf untuk menampilkan kelompok aplikasi terkait. `AlphabetRail` lama sudah dihapus.

| Efek | Perilaku |
|---|---|
| Gelombang (fisheye) | Huruf dekat jari membesar sampai +90%, bergeser 12dp ke arah daftar, dan berubah pink. Sebaran Gaussian, mengikuti jari dengan pegas. |
| Panel kaca | Saat disentuh, rail menampilkan panel gradien tipis + garis tepi yang muncul dengan pegas dan memudar saat jari dilepas. |
| Cahaya | Lingkaran cahaya pink lembut mengikuti posisi jari di belakang huruf. |
| Bubble | Menempel pada huruf terpilih dengan pegas, muncul dengan pop, sedikit meregang saat mengejar huruf target. |
| Odometer | Huruf di dalam bubble bergulir ke atas/bawah sesuai arah geser. |
| Penanda pasif | Huruf aktif ditandai saat disentuh; kelompok aplikasi yang sesuai ditampilkan sebagai flower drawer. |
| Haptik | Hanya saat huruf BERUBAH, mengikuti Settings > Productivity > Allow Haptic Feedback. |

Semua nilai per-frame dibaca di fase draw (`graphicsLayer`, `drawBehind`), sehingga 26 huruf tidak
recompose di setiap frame.

Perilaku:
- **App Drawer**: sentuhan/geser memilih huruf secara langsung; kelompok aplikasi pada huruf tersebut muncul dengan animasi flower reveal. Lepas jari mengunci pilihan terakhir.
- Slot ★ dihapus: sebelumnya hanya hiasan dan menggeser pemetaan jari ke huruf.

Konstanta penyetelan ada di bagian atas file: `WAVE_SIGMA` (lebar sebaran) dan `WAVE_SCALE` (besar pembesaran).
