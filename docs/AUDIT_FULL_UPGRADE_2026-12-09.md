# Maylove Launcher — Full Upgrade & Stability Audit

Tanggal: 2026-12-09  
Basis: `MayloveLauncher_AUDIT_DEEP_FIXED.zip` (159 file, 8.000 baris Kotlin utama)

## Ruang lingkup

- Audit source Kotlin, AndroidManifest, resource XML, Gradle, GitHub Actions, backup/restore, App Drawer, widget host, wallpaper, notifikasi/media, penggunaan aplikasi, dan pengelolaan aplikasi.
- Fokus: stabilitas terlebih dahulu, kemudian visual futuristic/cyber aurora.
- Mempertahankan applicationId, minSdk, targetSdk, dan skema host widget; menaikkan versionCode 9→10 dan versionName 1.2.9→1.3.0.

## Temuan dan perbaikan

1. **Backup dapat merusak tipe SharedPreferences.** Sebelum perbaikan, file backup yang dimodifikasi dapat memasukkan tipe berbeda untuk kunci internal yang sah (contoh `hidden_apps` sebagai String, bukan StringSet). Hal ini dapat memicu `ClassCastException` saat repository membaca preferensi. Import kini memakai allowlist kunci dan tipe untuk kedua file preferences, menolak kunci/tipe yang tidak dikenal, serta tetap memvalidasi batas ukuran, jumlah, dan nilai numerik.
2. **Indeks alfabet App Drawer tidak terhubung.** Komponen indeks alfabet dan model pengelompokan tersedia di source tetapi tidak digunakan oleh App Drawer. Rail alfabet futuristik kini dipasang di sisi kiri; kelompok aplikasi baru muncul setelah huruf disentuh/digeser; ruang konten diberi jarak agar bubble indeks tidak menutupi ikon. Pencarian tetap tersedia.
3. **Skala App Drawer tidak persisten.** Nilai zoom sebelumnya hanya disimpan di state composable dan dapat kembali ke 2x setelah proses/screen dibuat ulang. Skala kini menjadi preferensi persisten (`1.0x–3.0x`, default `2.0x`) dan penulisan ditunda 350 ms setelah perubahan gesture untuk menghindari penulisan preference setiap frame.
4. **Nilai float preferensi tidak seluruhnya dinormalisasi saat dibaca.** Nilai dari backup atau preference yang rusak dapat berupa NaN/tak hingga/di luar rentang. Pengaturan skala teks, wallpaper, opacity, tema, dan animasi kini dinormalisasi saat load; update text scale juga memakai rentang yang sama.
5. **Widget store menerima ID duplikat/tidak valid.** Pembacaan ID kini membuang nilai non-positif dan duplikat.
6. **Widget preview pada layar kecil dapat menerima lebar negatif.** Lebar preview sekarang memiliki batas minimum 160 dp.
7. **Pemakaian memori wallpaper terlalu longgar.** Wallpaper custom sebelumnya didekode sampai dua kali resolusi layar. Batas decode diturunkan ke resolusi layar untuk mengurangi risiko OOM.
8. **Backup import membaca file terlalu besar sebelum validasi.** Pembacaan file sekarang dibatasi hingga 1 MB sebelum seluruh data masuk memori.
9. **Intent eksternal tidak selalu menangani SecurityException.** Buka info aplikasi, copot aplikasi, dan fallback pencarian web kini menampilkan pesan aman jika sistem menolak intent.
10. **Cache ikon terlalu besar untuk perangkat memori rendah.** Kapasitas cache diturunkan dari 96 ke 64 ikon.
11. **Media controller dapat sudah tidak aktif ketika callback dilepas/dipasang.** Operasi callback sekarang dilindungi agar controller yang sudah mati tidak menjatuhkan notification listener.
12. **Navigasi Back memiliki kondisi duplikat.** Cabang identik dihapus.
13. **Visual futuristic.** Palet default fresh install, MaterialTheme, dan halaman Settings diperbarui menjadi Cyber Aurora (cyan/violet di atas navy), sementara tema Maylove Pink tetap tersedia sebagai preset.
14. **Wallpaper generator tidak punya fallback warna untuk daftar kosong.** Renderer sekarang memakai pasangan warna aman jika input kosong.
## Pemeriksaan yang dilakukan

- Struktur ZIP dibuka dan seluruh source/resource diperiksa.
- Seluruh XML di `app/src/main` diparse ulang dengan XML parser.
- Manifest, permission, exported component, package visibility, Gradle config, dependency versions, dan GitHub Actions ditinjau.
- Daftar kunci LauncherSettings dibandingkan dengan schema backup; seluruh 39 kunci settings tercakup.
- Pemeriksaan pola source untuk TODO/FIXME, force unwrap, receiver lifecycle, widget host, akses penyimpanan, dan penanganan exception.

## Fitur yang masih menjadi pekerjaan lanjutan

- Belum ada dukungan impor icon pack pihak ketiga atau editor bentuk ikon per aplikasi.
- Smart Categories/folder otomatis belum ditambahkan; App Drawer saat ini tetap memakai pengelompokan alfabet agar perilakunya deterministik.
- Pemetaan gesture bebas (aksi berbeda untuk swipe up/down/left/right) belum tersedia; gesture yang ada tetap mencakup double-tap Home, indeks alfabet, dan pinch-to-zoom.

## Batas verifikasi

Lingkungan audit tidak memiliki Gradle executable, Android SDK, atau akses jaringan untuk mengunduh Gradle/dependency. Karena itu `:app:testDebugUnitTest`, `:app:assembleDebug`, lint, dan uji perangkat nyata belum dapat dijalankan. ZIP/XML dan pemeriksaan statis bukan pengganti kompilasi Android. Jalankan workflow GitHub Actions sebelum memasang APK.
