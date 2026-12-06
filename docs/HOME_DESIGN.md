# Desain Home (premium)

Komponen bersama ada di `launcher/HomeKit.kt`; layar di `HomeScreen.kt`; blok info di `HomeExtras.kt`.

| Elemen | Perilaku |
|---|---|
| Sapaan + jam | Sapaan sesuai waktu (aksen tema), jam tipis dengan digit tabular. Digit yang berubah bergulir ke atas (odometer), digit lain diam. Bayangan halus untuk keterbacaan. |
| Entrance | Saat Home tampil, header, blok info, dan tiap favorit naik 28dp sambil memudar masuk, berjeda 55 ms per item (maks 9). Dimatikan setelah 1,1 dtk agar item yang tergulir masuk tidak beranimasi ulang. |
| Baris aplikasi | Menyusut ke 96,5% dengan pegas saat ditekan, sorotan kaca memudar masuk, tanpa ripple bawaan. Ikon di wadah gradien tipis + garis tepi, nama dengan bayangan teks, titik notifikasi bercahaya aksen. |
| Urutan favorit | Pindah atas/bawah dan perubahan daftar beranimasi (`animateItem`). |
| Tepi daftar | Memudar halus di atas (di bawah jam) dan bawah layar. |
| Latar | Gradien tema + scrim atas/bawah, kini digambar sampai di belakang status bar dan navigation bar (sebelumnya ada garis pemisah). |
| Kartu info | Permukaan kaca (gradien putih tipis + tepi halus). Media: batang equalizer bergerak hanya saat lagu diputar. Setiap kartu masuk dengan fade + naik; tinggi kolom beranimasi saat kartu muncul/hilang. |
| Tombol Cari/Pengaturan | Tombol bulat kaca (area sentuh 48dp) dengan skala pegas saat ditekan; menggantikan tautan teks kecil. |
| Tombol MaYlove | Cincin denyut lembut di belakang, tombol gradien aksen dengan cahaya, skala pegas saat ditekan. |
| Keadaan kosong | Kartu kaca dengan bintang yang melayang pelan dan teks panduan. |

Catatan teknis: nilai animasi dibaca di fase draw (`graphicsLayer`, `drawBehind`) sehingga tidak memicu recomposition per frame.
Animasi mengikuti skala animasi sistem Android; jika pengguna mematikan animasi, animasi tak berhingga ikut berhenti.
Animasi tak berhingga hanya berjalan saat dibutuhkan: tombol MaYlove (jika diaktifkan), keadaan kosong, dan equalizer saat lagu diputar.
