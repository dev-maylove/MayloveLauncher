# Zoom App Drawer

Kontrol utama App Drawer adalah gestur dua jari.

| Gestur | Efek |
|---|---|
| Cubit dua jari | Zoom 1×–4× di sekitar titik tengah kedua jari |
| Geser dua jari | Pan sambil zoom |
| Geser satu jari | Pan (hanya saat zoom > 1×; ketukan dan tekan-lama pada tile tetap berfungsi) |
| Ketuk dua kali area kosong | Ganti antara 1× (ringkas) dan 2× (bawaan) |

- **1×** = tampilan ringkas, seluruh aplikasi terlihat sekaligus.
- Yang diperbesar hanya tile aplikasi dan garis gradiennya; tombol bunga tetap berukuran dan berposisi tetap.
- **2×** (bawaan) = tile 100% lebih besar; posisi awal tengah-bawah agar tombol bunga dan ring favorit langsung terlihat.
- Pan dibatasi agar kanvas selalu menutupi seluruh area drawer.
- Zoom diterapkan pada satu `graphicsLayer` (tanpa recomposition per frame) dan dikembalikan ke 2× saat ukuran layar berubah.
- Garis gradien dari tombol ke tiap ikon menggantikan kelopak kaca lama (maks. 120 garis; 40 di mode efisien).
- `fitFlowerLayout` memperkecil ikon bertahap bila ada aplikasi tanpa slot (mulai sekitar 200 aplikasi), sehingga semua aplikasi tetap tampil.

## Favorit di App Drawer
- Tampilan normal hanya menampilkan aplikasi favorit; pencarian menampilkan semua aplikasi yang cocok.
- Tekan-lama favorit lalu **seret** = ubah urutan (pan 1 jari dinonaktifkan selama menyeret). Tekan-lama **tanpa menggeser** = buka menu (Hapus dari favorit, Pindah ke atas/bawah, Info aplikasi).
- Belum ada favorit: drawer menampilkan petunjuk cara menambahkannya lewat pencarian.
