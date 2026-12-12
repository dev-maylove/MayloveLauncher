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
Some features require Android permissions, such as notification access, calendar access, usage access, or device administrator access for Quick Lock. These permissions are optional and should be enabled only when you choose to use the related feature. You are responsible for reviewing the permissions requested by Android. Disabling a permission may make its related feature unavailable.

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
These Terms are subject to applicable laws, including mandatory consumer-protection rights in your jurisdiction. Developer: DeV_MaYLoVE\nEmail: devmayloveofficial@gmail.com\nFor support and legal questions, contact the developer at the email address above.

By continuing, you acknowledge that you have read and agree to these Terms & Conditions."""

    private const val termsId = """SYARAT & KETENTUAN
Ketentuan Jelas. Penggunaan Bertanggung Jawab. Pengalaman Lebih Baik.

Selamat datang di MaYlove Launcher. Dengan memilih “Setuju & Lanjutkan”, Anda menyatakan telah membaca dan menyetujui Syarat & Ketentuan ini. Jika tidak setuju, jangan lanjutkan penggunaan aplikasi.

1. TENTANG APLIKASI
MaYlove Launcher adalah aplikasi launcher Android yang disediakan secara gratis untuk penggunaan pribadi. Ketersediaan fitur dapat bergantung pada versi Android, kompatibilitas perangkat, pembatasan sistem, dan izin yang Anda berikan.

2. PENGGUNAAN YANG DIIZINKAN
Anda dapat memasang dan menggunakan aplikasi untuk keperluan pribadi yang sah. Anda tidak boleh menyalahgunakan aplikasi, mengganggu operasinya, atau menggunakannya dengan cara yang melanggar hukum. Anda tidak boleh menyalin, memodifikasi, mendistribusikan ulang, memberikan sublisensi, atau memanfaatkan aplikasi maupun komponen kepemilikannya untuk tujuan komersial tanpa izin pemegang hak atau dasar yang diperbolehkan hukum. Ketentuan ini tidak membatasi hak yang tidak dapat dibatasi menurut hukum.

3. FITUR & IZIN OPSIONAL
Beberapa fitur memerlukan izin Android, seperti akses notifikasi, kalender, penggunaan aplikasi, atau administrator perangkat untuk Quick Lock. Izin tersebut bersifat opsional dan sebaiknya diaktifkan hanya jika Anda memilih menggunakan fitur terkait. Anda bertanggung jawab untuk meninjau izin yang diminta Android. Menonaktifkan izin dapat menyebabkan fitur terkait tidak tersedia.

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
Ketentuan ini tunduk pada hukum yang berlaku, termasuk hak perlindungan konsumen yang wajib di wilayah Anda. Pengembang: DeV_MaYLoVE\nEmail: devmayloveofficial@gmail.com\nUntuk dukungan dan pertanyaan hukum, hubungi pengembang melalui alamat email tersebut.

Dengan melanjutkan, Anda menyatakan telah membaca dan menyetujui Syarat & Ketentuan ini."""

    private const val privacyEn = """PRIVACY POLICY
Your Privacy. Your Device. Your Control.

MaYlove Launcher is designed to keep launcher preferences on your device. The current application configuration does not request Android INTERNET permission; therefore, the application itself has no network permission to transmit your data to an external service.

1. LOCAL DATA
Settings, favorites, themes, and other supported launcher preferences are stored locally on your device. Backup files are created for you to store and manage yourself.

2. OPTIONAL PERMISSIONS
Notification access: used for notification indicators and counts. The launcher notification feature is designed not to display notification message content. Media information is accessed only when the Media Player feature is enabled and is displayed on screen.
Calendar: reads the next event for display and does not retain it in launcher storage.
Usage access: reads application usage duration for suggestions, sorting, and Usage Breaker functionality; usage information is not stored by the launcher.
Device administrator: used only for the screen-lock policy in Quick Lock.

3. THIRD-PARTY SERVICES
The application configuration currently contains no INTERNET permission and does not integrate analytics or advertising services. This statement describes the app configuration supplied for review and should be kept aligned with future releases and any added SDKs.

4. YOUR CHOICES
You can manage or revoke optional permissions through Android settings. Disabling a permission may affect the related feature.

5. CONTACT
Developer: DeV_MaYLoVE\nEmail: devmayloveofficial@gmail.com\nFor privacy questions, contact the developer at the email address above."""

    private const val privacyId = """KEBIJAKAN PRIVASI
Privasi Anda. Perangkat Anda. Kendali Anda.

MaYlove Launcher dirancang agar preferensi launcher tetap berada di perangkat Anda. Konfigurasi aplikasi saat ini tidak meminta izin INTERNET Android; karena itu aplikasi tidak memiliki izin jaringan untuk mengirimkan data Anda ke layanan eksternal.

1. DATA LOKAL
Pengaturan, favorit, tema, dan preferensi launcher lain yang didukung disimpan secara lokal di perangkat. File cadangan dibuat agar dapat Anda simpan dan kelola sendiri.

2. IZIN OPSIONAL
Akses notifikasi: digunakan untuk indikator dan jumlah notifikasi. Fitur notifikasi launcher dirancang agar tidak menampilkan isi pesan notifikasi. Informasi media hanya diakses ketika fitur Pemutar Media diaktifkan dan ditampilkan di layar.
Kalender: membaca acara berikutnya untuk ditampilkan dan tidak menyimpannya dalam penyimpanan launcher.
Akses penggunaan: membaca durasi penggunaan aplikasi untuk rekomendasi, pengurutan, dan fungsi Usage Breaker; informasi penggunaan tidak disimpan oleh launcher.
Administrator perangkat: hanya digunakan untuk kebijakan penguncian layar pada Quick Lock.

3. LAYANAN PIHAK KETIGA
Konfigurasi aplikasi saat ini tidak memiliki izin INTERNET dan tidak mengintegrasikan layanan analitik atau periklanan. Pernyataan ini menjelaskan konfigurasi aplikasi yang diberikan untuk ditinjau dan harus disesuaikan jika ada perubahan pada rilis mendatang atau penambahan SDK.

4. PILIHAN ANDA
Anda dapat mengelola atau mencabut izin opsional melalui pengaturan Android. Menonaktifkan izin dapat memengaruhi fitur terkait.

5. KONTAK
Pengembang: DeV_MaYLoVE\nEmail: devmayloveofficial@gmail.com\nUntuk pertanyaan privasi, hubungi pengembang melalui alamat email tersebut."""

    private const val licensesEn = """OPEN SOURCE LICENSES & NOTICES
Built with Open Source. Powered by Collaboration.

MaYlove Launcher includes open-source components. We acknowledge the developers and communities who maintain these projects.

COMPONENTS IDENTIFIED IN THE PROJECT
• AndroidX: Core, Activity, Lifecycle
• Jetpack Compose: UI, Foundation, Material 3, Material Icons
• Kotlin and kotlinx.coroutines

LICENSE INFORMATION — LICENSES ARE COMPONENT-SPECIFIC

APPLICATION RUNTIME DEPENDENCIES
• AndroidX Core KTX 1.17.0, Activity Compose 1.12.4, Lifecycle Runtime KTX 2.9.4
• Jetpack Compose UI, UI Tooling Preview, Animation, Material 3, Material Icons Extended — versions selected by Compose BOM 2026.06.01
• Kotlin standard library and kotlinx.coroutines, where brought in transitively by the declared AndroidX/Compose artifacts
These project components are generally distributed under Apache License 2.0. Verify the exact artifact notices in the resolved release dependency report.

TEST DEPENDENCIES (NOT PACKAGED AS APP RUNTIME)
• JUnit 4.13.2 — Eclipse Public License 1.0 (EPL-1.0)
• org.json:json 20260814 — JSON License (the JSON.org license; not Apache 2.0)

BUILD TOOLS (NOT APP RUNTIME DEPENDENCIES)
• Android Gradle Plugin 9.5.3
• Kotlin Compose Gradle Plugin 2.5.0
• Gradle 9.9.4 in the supplied CI workflow
Consult each tool's own distribution and license notices. Build tools and test-only dependencies are listed separately because they are not runtime components shipped as part of the launcher APK.

LICENSE TEXTS
Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
Eclipse Public License 1.0: https://www.eclipse.org/legal/epl-v10.html
JSON License: https://www.json.org/license.html

TRANSITIVE DEPENDENCIES
The lists above identify declared direct dependencies and known license families; they are not a claim that every transitive artifact has been enumerated. Gradle resolves transitive artifacts according to the repositories, metadata, constraints, and resolution rules used for a particular build. Generate and review the release runtime and test dependency reports before every distribution. See docs/DEPENDENCY_LICENSE_AUDIT.md.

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

INFORMASI LISENSI — LISENSI BERLAKU PER KOMPONEN

DEPENDENCY RUNTIME APLIKASI
• AndroidX Core KTX 1.17.0, Activity Compose 1.12.4, Lifecycle Runtime KTX 2.9.4
• Jetpack Compose UI, UI Tooling Preview, Animation, Material 3, Material Icons Extended — versinya dipilih oleh Compose BOM 2026.06.01
• Kotlin standard library dan kotlinx.coroutines, jika dibawa secara transitif oleh artefak AndroidX/Compose yang dideklarasikan
Komponen proyek tersebut pada umumnya didistribusikan dengan Apache License 2.0. Verifikasi pemberitahuan artefak yang tepat melalui laporan dependency rilis yang telah di-resolve.

DEPENDENCY PENGUJIAN (BUKAN RUNTIME APK)
• JUnit 4.13.2 — Eclipse Public License 1.0 (EPL-1.0)
• org.json:json 20260814 — JSON License (lisensi JSON.org; bukan Apache 2.0)

BUILD TOOLS (BUKAN DEPENDENCY RUNTIME APLIKASI)
• Android Gradle Plugin 9.5.3
• Kotlin Compose Gradle Plugin 2.5.0
• Gradle 9.9.4 pada workflow CI yang disertakan
Periksa pemberitahuan distribusi dan lisensi masing-masing tool. Build tools dan dependency pengujian dicantumkan terpisah karena bukan komponen runtime launcher yang dikemas ke APK.

TEKS LISENSI
Apache License 2.0: https://www.apache.org/licenses/LICENSE-2.0
Eclipse Public License 1.0: https://www.eclipse.org/legal/epl-v10.html
JSON License: https://www.json.org/license.html

DEPENDENCY TRANSITIF
Daftar di atas mengidentifikasi dependency langsung yang dideklarasikan dan keluarga lisensi yang diketahui; daftar ini bukan klaim bahwa seluruh artefak transitif telah terinventarisasi. Gradle menyelesaikan artefak transitif berdasarkan repository, metadata, constraint, dan aturan resolusi pada build tertentu. Buat dan tinjau laporan dependency runtime rilis serta pengujian sebelum setiap distribusi. Lihat docs/DEPENDENCY_LICENSE_AUDIT.md.

HAK CIPTA & ATRIBUSI
Hak cipta dan atribusi tetap dimiliki penulis serta pemegang hak cipta masing-masing. Pemberitahuan dan ketentuan lisensi yang diwajibkan harus tetap disertakan ketika komponen terkait didistribusikan ulang.

MA YLOVE LAUNCHER
Lisensi pihak ketiga hanya berlaku untuk komponen masing-masing. Lisensi tersebut tidak dengan sendirinya memberikan hak untuk menyalin, memodifikasi, mendistribusikan ulang, atau memanfaatkan merek, aset orisinal, desain, maupun kode kepemilikan MaYlove Launcher untuk tujuan komersial.

Untuk pemberitahuan yang lengkap dan sesuai dengan rilis, laporan dependency dan lisensi dari build yang akan didistribusikan harus diperiksa terlebih dahulu."""
}
