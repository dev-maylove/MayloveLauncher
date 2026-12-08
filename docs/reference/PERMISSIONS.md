# Permission Update — 2026-12-08

Added the following declarations to `app/src/main/AndroidManifest.xml`:

- `android.permission.INTERNET`: normal permission; granted automatically at install time. Enables network access but does not itself implement an online wallpaper provider or any other network feature.
- `android.permission.WRITE_SETTINGS`: special app access. Declaring it does not grant access. The user must explicitly enable **Allow modifying system settings** for MaYLove Launcher in Android Settings. Before attempting a protected settings write, app code should check `Settings.System.canWrite(context)` and, when false, direct the user to `Settings.ACTION_MANAGE_WRITE_SETTINGS` with the app package URI.

No runtime permission dialog is required for `INTERNET`. No broad storage permission was added.

## Pembaruan 1.2.5
`android.permission.INTERNET` dicabut: tidak ada kode jaringan di aplikasi, dan teks "Tentang" di Settings sudah menyatakan launcher tidak memiliki izin INTERNET. Pencarian web dan cuaca dibuka lewat browser (`ACTION_VIEW`) yang tidak butuh izin ini. Tambahkan kembali hanya saat fitur online benar-benar dibuat.
