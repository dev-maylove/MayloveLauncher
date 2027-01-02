package com.maylove.launcher.ui

/** Bilingual legal copy for MaYlove Launcher. Keep language selection explicit. */
object LegalDocuments {
    fun terms(language: String): String = if (language == "id") termsId else termsEn
    fun privacy(language: String): String = if (language == "id") privacyId else privacyEn
    fun licenses(language: String): String = if (language == "id") licensesId else licensesEn

    private const val termsEn = """TERMS & CONDITIONS
Clear Terms. Responsible Use. A Better Experience.

Welcome to MaYlove Launcher. By selecting “Agree & Continue”, you confirm that you have read and accepted these Terms & Conditions. If you do not agree, do not proceed with using the application.

1. ABOUT THE APPLICATION
MaYlove Launcher is an Android launcher provided free of charge for personal use. Features may depend on your Android version, device compatibility, system restrictions, and permissions you choose to grant.

2. PERMITTED USE
You may install and use the application for your personal, lawful purposes. You must not misuse the application, interfere with its operation, or use it in violation of applicable laws. You must not copy, modify, redistribute, sublicense, or commercially exploit the application or its proprietary components unless authorized by the rights holder or permitted by applicable law. Nothing in these Terms limits rights that cannot legally be restricted.

3. OPTIONAL FEATURES & PERMISSIONS
Some features require Android permissions, such as notification access, calendar access, usage access, display over other apps for the notification popup, or device administrator access for Quick Lock. These permissions are optional and should be enabled only when you choose to use the related feature. You are responsible for reviewing the permissions requested by Android. Disabling a permission may make its related feature unavailable.

4. YOUR RESPONSIBILITIES
You are responsible for your device, its security, the permissions you grant, and the way you use the launcher. You are also responsible for managing applications you hide, uninstall, or open through the launcher, and for ensuring that your use complies with applicable laws and third-party terms.

5. SETTINGS, BACKUPS & DATA
Launcher settings and supported preferences are stored locally on your device, as described in the Privacy Policy. You are responsible for creating and safely storing backup files. We cannot guarantee recovery of data lost through device failure, accidental deletion, application removal, operating-system changes, or failure to retain a backup. MaYlove Launcher does not guarantee the preservation or operation of data belonging to other applications.

6. UPDATES & AVAILABILITY
We may update, improve, change, suspend, or discontinue features where reasonably necessary, including to maintain compatibility, security, or functionality. We do not guarantee uninterrupted availability or compatibility with every device or Android version.

7. DISCLAIMER OF WARRANTIES
To the fullest extent permitted by applicable law, the application is provided “AS IS” and “AS AVAILABLE”, without warranties of any kind, whether express or implied. We do not warrant that the application will be error-free, uninterrupted, compatible with every device, or suitable for every particular purpose.

8. LIMITATION OF LIABILITY
To the fullest extent permitted by applicable law, the developer will not be liable for indirect, incidental, special, or consequential loss arising from use of, or inability to use, the application. This may include data loss, device issues, incompatibility, or interruptions caused by third-party software, device manufacturers, or operating-system changes. Nothing in these Terms excludes liability that cannot legally be excluded or limits mandatory consumer rights.

9. THIRD-PARTY SOFTWARE
The application may include open-source and third-party components. Those components remain subject to their respective licenses and notices. See “Open Source Licenses & Notices” in the application for further information.

10. TERMINATION
You may stop using the application at any time by uninstalling it. Rights to use the application may end if these Terms are materially breached, subject to applicable law.

11. CHANGES TO THESE TERMS
We may revise these Terms to reflect application changes or legal requirements. The current version will be made available in the application or through its official distribution channel. Where required by law, material changes will be presented for renewed acceptance.

12. GOVERNING LAW & CONTACT
These Terms are subject to applicable laws, including mandatory consumer-protection rights in your jurisdiction.

Developer: DeV_MaYLoVE
Contact: devmayloveofficial@gmail.com

For questions about these Terms, contact the developer using the address above.

By continuing, you acknowledge that you have read and agree to these Terms & Conditions."""

    private const val termsId = """SYARAT & KETENTUAN
Ketentuan Jelas. Penggunaan Bertanggung Jawab. Pengalaman Lebih Baik.

Selamat datang di MaYlove Launcher. Dengan memilih “Setuju & Lanjutkan”, Anda menyatakan telah membaca dan menyetujui Syarat & Ketentuan ini. Jika tidak setuju, jangan lanjutkan penggunaan aplikasi.

1. TENTANG APLIKASI
MaYlove Launcher adalah aplikasi launcher Android yang disediakan secara gratis untuk penggunaan pribadi. Ketersediaan fitur dapat bergantung pada versi Android, kompatibilitas perangkat, pembatasan sistem, dan izin yang Anda berikan.

2. PENGGUNAAN YANG DIIZINKAN
Anda dapat memasang dan menggunakan aplikasi untuk keperluan pribadi yang sah. Anda tidak boleh menyalahgunakan aplikasi, mengganggu operasinya, atau menggunakannya dengan cara yang melanggar hukum. Anda tidak boleh menyalin, memodifikasi, mendistribusikan ulang, memberikan sublisensi, atau memanfaatkan aplikasi maupun komponen kepemilikannya untuk tujuan komersial tanpa izin pemegang hak atau dasar yang diperbolehkan hukum. Ketentuan ini tidak membatasi hak yang tidak dapat dibatasi menurut hukum.

3. FITUR & IZIN OPSIONAL
Beberapa fitur memerlukan izin Android, seperti akses notifikasi, kalender, penggunaan aplikasi, tampil di atas aplikasi lain untuk popup notifikasi, atau administrator perangkat untuk Quick Lock. Izin tersebut bersifat opsional dan sebaiknya diaktifkan hanya jika Anda memilih menggunakan fitur terkait. Anda bertanggung jawab untuk meninjau izin yang diminta Android. Menonaktifkan izin dapat menyebabkan fitur terkait tidak tersedia.

4. TANGGUNG JAWAB PENGGUNA
Anda bertanggung jawab atas perangkat, keamanannya, izin yang diberikan, dan cara menggunakan launcher. Anda juga bertanggung jawab atas pengelolaan aplikasi yang disembunyikan, dihapus, atau dibuka melalui launcher, serta memastikan penggunaan mematuhi hukum dan ketentuan pihak ketiga yang berlaku.

5. PENGATURAN, CADANGAN & DATA
Pengaturan launcher dan preferensi yang didukung disimpan secara lokal pada perangkat, sebagaimana dijelaskan dalam Kebijakan Privasi. Anda bertanggung jawab membuat dan menyimpan file cadangan dengan aman. Kami tidak menjamin pemulihan data yang hilang akibat kerusakan perangkat, penghapusan tidak sengaja, penghapusan aplikasi, perubahan sistem operasi, atau tidak tersedianya file cadangan. MaYlove Launcher tidak menjamin terjaganya data maupun operasi aplikasi lain.

6. PEMBARUAN & KETERSEDIAAN
Kami dapat memperbarui, meningkatkan, mengubah, menangguhkan, atau menghentikan fitur apabila diperlukan secara wajar, termasuk untuk menjaga kompatibilitas, keamanan, atau fungsi aplikasi. Kami tidak menjamin aplikasi selalu tersedia tanpa gangguan atau kompatibel dengan setiap perangkat maupun versi Android.

7. PENYANGKALAN JAMINAN
Sejauh diperbolehkan hukum, aplikasi disediakan “SEBAGAIMANA ADANYA” dan “SEBAGAIMANA TERSEDIA”, tanpa jaminan apa pun, baik tersurat maupun tersirat. Kami tidak menjamin aplikasi bebas kesalahan, selalu tersedia, kompatibel dengan semua perangkat, atau sesuai untuk setiap kebutuhan tertentu.

8. BATASAN TANGGUNG JAWAB
Sejauh diperbolehkan hukum, pengembang tidak bertanggung jawab atas kerugian tidak langsung, insidental, khusus, atau konsekuensial yang timbul dari penggunaan atau ketidakmampuan menggunakan aplikasi. Hal ini dapat mencakup kehilangan data, masalah perangkat, ketidakcocokan, atau gangguan akibat perangkat lunak pihak ketiga, produsen perangkat, maupun perubahan sistem operasi. Tidak ada ketentuan yang mengecualikan tanggung jawab yang menurut hukum tidak dapat dikecualikan atau membatasi hak konsumen yang bersifat wajib.

9. PERANGKAT LUNAK PIHAK KETIGA
Aplikasi dapat menyertakan komponen open source dan pihak ketiga. Komponen tersebut tetap tunduk pada lisensi dan pemberitahuan masing-masing. Lihat “Lisensi & Pemberitahuan Open Source” di dalam aplikasi untuk informasi lebih lanjut.

10. PENGHENTIAN PENGGUNAAN
Anda dapat berhenti menggunakan aplikasi kapan saja dengan menghapusnya dari perangkat. Hak penggunaan dapat berakhir apabila terjadi pelanggaran material terhadap ketentuan ini, dengan tetap mengikuti hukum yang berlaku.

11. PERUBAHAN KETENTUAN
Kami dapat memperbarui ketentuan ini untuk menyesuaikan perubahan aplikasi atau persyaratan hukum. Versi terkini akan tersedia di aplikasi atau saluran distribusi resminya. Jika diwajibkan hukum, perubahan material akan ditampilkan untuk memperoleh persetujuan ulang.

12. HUKUM & KONTAK
Ketentuan ini tunduk pada hukum yang berlaku, termasuk hak perlindungan konsumen yang wajib di wilayah Anda.

Pengembang: DeV_MaYLoVE
Kontak: devmayloveofficial@gmail.com

Untuk pertanyaan mengenai Syarat & Ketentuan ini, hubungi pengembang melalui alamat di atas.

Dengan melanjutkan, Anda menyatakan telah membaca dan menyetujui Syarat & Ketentuan ini."""

    private const val privacyEn = """PRIVACY POLICY
Your Privacy. Your Device. Your Control.

Version 1.6.3 · Last updated: 2 January 2027

MaYlove Launcher does not request the Android INTERNET permission and contains no analytics or advertising services.

1. LOCAL DATA
Settings, favorites, folders, themes, and other launcher preferences are stored on your device. You manage the backup files you create. Android system backup or device transfer, if you enable it, may copy some launcher data; the main settings file and widget IDs are excluded.

2. OPTIONAL PERMISSIONS
Notification access: used for indicators and counts. Notification titles and text are read and displayed only when Notification previews is on. They are held in temporary memory and not saved. Media information is used only when Media Player is on.
Notification popup: if you turn it on, new notifications appear over other apps, using the display-over-other-apps permission and a foreground service with an ongoing notification. With previews off, only the app name is shown. Anyone who can see your screen can see the popup.
Notifications (Android 13+): used to show the popup service notification.
Calendar: reads the next event for display.
Usage access: used for suggestions, sorting, and Usage Breaker.
Nearby devices (Bluetooth): requested only for the related device feature.
Device administrator: used only to lock the screen with Quick Lock.

3. LINKS TO OTHER APPS
When you open a web search, weather forecast, or project link, your browser or the other app handles it under its own privacy policy.

4. YOUR CHOICES
Turn features off in MaYlove or revoke permissions in Android settings at any time. Uninstalling removes the app’s data from the device.

5. CONTACT
Developer: DeV_MaYLoVE
Email: devmayloveofficial@gmail.com"""

    private const val privacyId = """KEBIJAKAN PRIVASI
Privasi Anda. Perangkat Anda. Kendali Anda.

Versi 1.6.3 · Terakhir diperbarui: 2 Januari 2027

MaYlove Launcher tidak meminta izin INTERNET Android dan tidak memuat layanan analitik atau iklan.

1. DATA LOKAL
Pengaturan, favorit, folder, tema, dan preferensi launcher lain disimpan di perangkat Anda. File cadangan yang Anda buat Anda kelola sendiri. Cadangan sistem atau pemindahan perangkat Android, jika Anda aktifkan, dapat menyalin sebagian data launcher; file pengaturan utama dan ID widget dikecualikan.

2. IZIN OPSIONAL
Akses notifikasi: untuk indikator dan jumlah notifikasi. Judul dan isi notifikasi hanya dibaca dan ditampilkan jika Pratinjau notifikasi aktif. Keduanya disimpan sementara di memori dan tidak disimpan permanen. Informasi media hanya dipakai jika Pemutar Media aktif.
Popup notifikasi: jika Anda aktifkan, notifikasi baru muncul di atas aplikasi lain, memakai izin tampil di atas aplikasi lain dan foreground service dengan notifikasi tetap. Jika pratinjau mati, hanya nama aplikasi yang tampil. Siapa pun yang melihat layar Anda dapat melihat popup.
Notifikasi (Android 13+): untuk menampilkan notifikasi layanan popup.
Kalender: membaca acara berikutnya untuk ditampilkan.
Akses penggunaan: untuk saran, pengurutan, dan Usage Breaker.
Perangkat terdekat (Bluetooth): diminta hanya untuk fitur perangkat terkait.
Administrator perangkat: hanya untuk mengunci layar dengan Kunci Cepat.

3. TAUTAN KE APLIKASI LAIN
Saat Anda membuka pencarian web, prakiraan cuaca, atau tautan proyek, browser atau aplikasi tersebut menanganinya sesuai kebijakan privasinya sendiri.

4. PILIHAN ANDA
Matikan fitur di MaYlove atau cabut izin di pengaturan Android kapan saja. Menghapus aplikasi akan menghapus data aplikasi dari perangkat.

5. KONTAK
Pengembang: DeV_MaYLoVE
Email: devmayloveofficial@gmail.com"""

    private const val licensesEn = """OPEN SOURCE LICENSES & NOTICES
Built with Open Source. Powered by Collaboration.

MaYlove Launcher includes open-source components. We acknowledge the developers and communities who maintain these projects.

COMPONENTS IDENTIFIED IN THE PROJECT
• AndroidX: Core, Activity, Lifecycle
• Jetpack Compose: UI, Foundation, Material 3, Material Icons
• Kotlin and kotlinx.coroutines

LICENSE INFORMATION
The project includes dependencies and tooling that are subject to different license terms. Keep these categories distinct:

• Apache License 2.0 — applies to the relevant AndroidX and Jetpack Compose components.
• EPL-1.0 — applies only to components whose published license metadata identifies the Eclipse Public License 1.0.
• JSON License — applies to the JSON implementation where that license is declared.

Each dependency remains governed by the license applicable to its exact artifact and version. Review the dependency's own license notice before redistribution.

REFERENCE BUILD TOOLCHAIN
• Android Gradle Plugin: 9.5.3
• Kotlin: 2.5.0
• Jetpack Compose BOM: 2026.06.01

License references:
https://www.apache.org/licenses/LICENSE-2.0
https://www.eclipse.org/legal/epl-1.0/
https://www.json.org/license.html

COPYRIGHT & ATTRIBUTION
Copyright and attribution rights remain with the respective authors and copyright holders. Required notices and license conditions must be preserved when redistributing the applicable components.

MA YLOVE LAUNCHER
Third-party licenses apply only to their respective components. They do not, by themselves, grant rights to copy, modify, redistribute, or commercially exploit MaYlove Launcher’s own branding, original assets, design, or proprietary code.

For a complete and release-accurate notice, the dependency and license report for the exact build should be reviewed before distribution."""

    private const val licensesId = """LISENSI & PEMBERITAHUAN OPEN SOURCE
Dibangun dengan Open Source. Didukung Kolaborasi.

MaYlove Launcher menyertakan komponen sumber terbuka. Kami mengapresiasi para pengembang dan komunitas yang memelihara proyek-proyek tersebut.

KOMPONEN YANG TERIDENTIFIKASI DALAM PROYEK
• AndroidX: Core, Activity, Lifecycle
• Jetpack Compose: UI, Foundation, Material 3, Material Icons
• Kotlin dan kotlinx.coroutines

INFORMASI LISENSI
Proyek ini menggunakan dependency dan toolchain yang tunduk pada ketentuan lisensi berbeda. Kategori berikut harus dibedakan:

• Apache License 2.0 — berlaku untuk komponen AndroidX dan Jetpack Compose terkait.
• EPL-1.0 — hanya berlaku untuk komponen yang metadata lisensi terbitannya menyatakan Eclipse Public License 1.0.
• JSON License — berlaku untuk implementasi JSON apabila lisensi tersebut dinyatakan.

Setiap dependency tetap tunduk pada lisensi yang berlaku untuk artefak dan versi spesifiknya. Periksa pemberitahuan lisensi masing-masing dependency sebelum distribusi ulang.

REFERENSI TOOLCHAIN BUILD
• Android Gradle Plugin: 9.5.3
• Kotlin: 2.5.0
• Jetpack Compose BOM: 2026.06.01

Referensi lisensi:
https://www.apache.org/licenses/LICENSE-2.0
https://www.eclipse.org/legal/epl-1.0/
https://www.json.org/license.html

HAK CIPTA & ATRIBUSI
Hak cipta dan atribusi tetap dimiliki penulis serta pemegang hak cipta masing-masing. Pemberitahuan dan ketentuan lisensi yang diwajibkan harus tetap disertakan ketika komponen terkait didistribusikan ulang.

MA YLOVE LAUNCHER
Lisensi pihak ketiga hanya berlaku untuk komponen masing-masing. Lisensi tersebut tidak dengan sendirinya memberikan hak untuk menyalin, memodifikasi, mendistribusikan ulang, atau memanfaatkan merek, aset orisinal, desain, maupun kode kepemilikan MaYlove Launcher untuk tujuan komersial.

Untuk pemberitahuan yang lengkap dan sesuai dengan rilis, laporan dependency dan lisensi dari build yang akan didistribusikan harus diperiksa terlebih dahulu."""
}
