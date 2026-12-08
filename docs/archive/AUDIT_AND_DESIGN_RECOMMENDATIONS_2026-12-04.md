> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Audit mendalam & rekomendasi desain Maylove Launcher — 4 Desember 2026

## Ringkasan

Arsip berisi proyek Android Kotlin + Jetpack Compose. Struktur inti sudah terpisah cukup baik: repository aplikasi/favorit, router layar, Home, All Apps, Settings, widget host, dan notification listener. Identitas visual saat ini adalah home transparan di atas wallpaper dengan daftar favorit vertikal, indeks alfabet kiri, serta Settings gelap bernuansa ungu/pink.

Perbaikan source pada putaran ini:
- Menambahkan feedback sentuhan pada baris aplikasi: skala turun halus saat ditekan lalu kembali ke ukuran normal dengan spring.
- Memisahkan `MutableInteractionSource` per baris agar state tekan tidak saling berbagi.
- Menonaktifkan ripple default pada baris karena feedback skala menjadi indikator sentuhan utama.
- Menambahkan deskripsi konten pada bitmap ikon aplikasi.

## Temuan audit

### Baik / dipertahankan
- Tidak memakai `QUERY_ALL_PACKAGES`; daftar aplikasi dicari melalui intent launcher yang dideklarasikan di `<queries>`.
- Notification listener menghitung notifikasi per paket dan tidak membaca isi/judul notifikasi.
- Favorit disimpan dalam urutan yang dapat diubah dan memiliki jalur migrasi dari format StringSet lama.
- Widget memakai siklus alokasi ID, bind, konfigurasi opsional, commit, dan penghapusan.
- Navigasi utama memakai `AnimatedContent`, termasuk transisi vertikal untuk All Apps dan horizontal untuk Settings/Widgets.
- Daftar aplikasi memakai key stabil berbasis package name.
- Build release mengaktifkan R8 dan resource shrinking.

### Temuan / risiko
1. **Build belum dapat diverifikasi di lingkungan audit.** ZIP tidak menyertakan Gradle Wrapper dan lingkungan ini tidak menyediakan executable Gradle maupun Android SDK. Perubahan source perlu diuji di Android Studio/CI.
2. **Cakupan test terbatas.** Unit test hanya menguji model daftar aplikasi. Belum ada Compose UI test atau instrumentation test untuk gesture, widget binding, notification permission, dan lifecycle.
3. **Fitur produktivitas belum setara fitur native launcher penuh.** Beberapa item hanya membuka halaman pengaturan Android/aplikasi lain; belum ada integrasi kalender, cuaca, usage stats, media controls, folder internal, atau hide-app internal.
4. **Bagian tema masih prototipe.** Aksi apply theme memberi keterangan preview; pemilih wallpaper/tema belum menjadi sistem tema persisten penuh.
5. **Gestur Home terbatas.** Source mengimplementasikan double-tap untuk membuka All Apps dan ketuk kontrol yang tersedia. Swipe/gesture yang dapat dikustomisasi belum tersedia.
6. **Cache ikon tidak memiliki invalidasi eksplisit.** Ikon yang berubah setelah update aplikasi dapat tertahan sampai proses launcher dimulai ulang.
7. **Perbedaan bahasa.** Home dominan Bahasa Indonesia, sementara sebagian Settings/Widget memakai bahasa Inggris. Konsistensi lokalisasi perlu dirapikan.
8. **Kontras di atas wallpaper bervariasi.** Scrim saat ini ringan; wallpaper yang sangat terang/ramai dapat menurunkan keterbacaan jam, label, dan ikon indeks.
9. **Feedback interaksi sebelumnya minim.** Baris aplikasi belum memiliki animasi tekan yang eksplisit; ditambahkan pada putaran ini.

## Rekomendasi tampilan

### Arah visual: Minimal Premium / Aurora Glass
Pertahankan konsep Niagara-like berupa home yang lapang dan daftar vertikal, tetapi poles menjadi identitas Maylove:
- Wallpaper tetap menjadi latar, dengan gradient scrim hitam transparan dari bawah ke atas agar teks konsisten terbaca.
- Jam besar 52–60sp, bobot light, tanggal kecil; tambahkan aksen pink-lavender tipis, bukan glow berlebihan.
- Favorit tampil sebagai daftar ikon 42–46dp + label. Jaga jarak baris 12–16dp dan target sentuh minimal 48dp.
- Indeks alfabet tetap setengah tinggi layar di sisi kiri; huruf aktif memakai pill/bubble transparan dengan glow lembut.
- Search di All Apps menjadi bidang glass dengan radius 18–22dp, ikon jelas, tombol clear, dan empty state yang informatif.
- Settings menggunakan kartu gelap berlapis (surface #140C24 / #1C1233), aksen pink untuk state aktif, serta satu skala radius konsisten (16–22dp).
- Hindari gradient neon di setiap komponen. Gunakan satu aksen utama dan satu aksen sekunder agar tidak terasa ramai.
- Tambahkan pilihan ukuran ikon, kepadatan daftar, scrim wallpaper, dan gaya label setelah sistem preferensi benar-benar terhubung.

### Rekomendasi animasi
| Interaksi | Rekomendasi |
|---|---|
| Tekan ikon/baris aplikasi | Scale 0.975 → 1.0, spring cepat 140–220ms; sudah ditambahkan |
| Buka All Apps | Fade + naik 8–12% tinggi layar, 220–280ms |
| Kembali ke Home | Fade + turun halus, 180–240ms |
| Buka Settings/Widgets | Slide horizontal pendek 15–20% layar + fade |
| Scroll indeks alfabet | Bubble mengikuti jari, spring ringan; haptic hanya saat huruf berubah |
| Favorit ditambah/dihapus | AnimatedVisibility fade + scale; pertahankan posisi item stabil |
| Pencarian | Fokus otomatis hanya ketika diminta; hasil berubah tanpa transisi besar |
| Buka menu long-press | Menu native Material dengan haptic LongPress |
| Jam | Tidak perlu animasi berkedip; cukup update menit tanpa efek mencolok |

### Prinsip performa animasi
- Hindari animasi infinite pada semua ikon atau semua baris.
- Animasi hanya pada elemen yang sedang berinteraksi atau masuk/keluar layar.
- Gunakan stable keys pada LazyColumn dan jangan memuat ikon lewat main thread.
- Jangan menambahkan blur berat ke seluruh wallpaper; gunakan gradient/scrim murah.
- Hormati pengaturan Reduce motion jika kelak ditambahkan.

## Prioritas pengerjaan berikutnya

**P0 — stabilitas**
- Sertakan Gradle Wrapper dan pastikan CI `testDebugUnitTest` + `assembleDebug` lolos.
- Tambahkan UI test untuk navigasi Home/All Apps/Settings dan pencarian.
- Uji lifecycle ketika Home ditekan berulang, aplikasi diinstal/dihapus, dan widget dikonfigurasi/dibatalkan.

**P1 — polish**
- Terapkan scrim adaptif dan konsistensi Bahasa Indonesia.
- Tambahkan animasi favorit masuk/keluar dan transisi search yang ringan.
- Perbaiki invalidasi cache ikon setelah package update/remove.

**P2 — fitur**
- Gesture swipe yang bisa dipetakan pengguna.
- Kalender/cuaca/media hanya setelah sumber data, izin, dan fallback ditentukan.
- Tema persisten (warna, wallpaper, icon size, typography), bukan sekadar preview.

## Batas verifikasi

Tidak ada klaim bahwa APK berhasil dibangun. Jalankan di lingkungan Android:
```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```
Setelah Gradle Wrapper ditambahkan, gunakan `./gradlew` agar versi build konsisten. Lakukan pengujian pada setidaknya satu perangkat API 26–29 dan satu perangkat API 34–35.
