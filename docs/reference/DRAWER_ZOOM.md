# App Drawer: Pinch-to-Zoom

App Drawer menggunakan gesture dua jari untuk memperbesar atau memperkecil kumpulan tile aplikasi. Skala dibatasi oleh konstanta minimum dan maksimum di `LoveShapeDrawer.kt`. Ketika diperbesar, gerakan dua jari juga menggeser kanvas agar area yang ingin dilihat tetap dapat dijangkau.

- Tombol bunga tidak ikut diperbesar; kontrol utama tetap berada di posisi tetap.
- Ketika zoom aktif, satu jari dapat menggeser kanvas selama tidak sedang melakukan drag tile.
- Tekan lama tile favorit lalu seret untuk mengubah urutan.
- Lepas gesture atau kembali ke skala normal untuk mengembalikan tampilan awal.
