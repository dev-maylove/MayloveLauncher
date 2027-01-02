package com.maylove.launcher.launcher

import androidx.compose.material.icons.outlined.CheckCircle
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import com.maylove.launcher.settings.toShareText
import com.maylove.launcher.settings.parseShareText
import com.maylove.launcher.settings.ThemeSpec
import com.maylove.launcher.settings.ReadyThemes
import com.maylove.launcher.settings.DEFAULT_TOP
import com.maylove.launcher.settings.DEFAULT_DIM
import com.maylove.launcher.settings.DEFAULT_BOTTOM
import com.maylove.launcher.settings.AccentChoices
import com.maylove.launcher.usage.UsageRepository
import com.maylove.launcher.system.QuickLock
import com.maylove.launcher.backup.BackupManager
import com.maylove.launcher.apps.AppInfo
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import java.io.File
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.pm.PackageManager
import android.os.Build
import android.bluetooth.BluetoothAdapter
import android.speech.RecognizerIntent
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.ComponentName
import android.app.WallpaperManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material3.Icon
import android.graphics.BitmapFactory
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.BuildConfig
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.ui.LegalDocuments
import com.maylove.launcher.notifications.LauncherNotificationListener


private fun showPairedBluetoothDevices(context: android.content.Context, show: (String) -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        try { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
        catch (_: Exception) { Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Pengaturan Bluetooth tidak tersedia"), Toast.LENGTH_SHORT).show() }
        return
    }
    try {
        val adapter = context.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter
        val devices = adapter?.bondedDevices.orEmpty().mapNotNull { it.name?.takeIf(String::isNotBlank) }
        show(if (devices.isEmpty()) com.maylove.launcher.ui.localizedUiText("Belum ada perangkat yang dipasangkan. Buka Pengaturan Bluetooth untuk memasangkan perangkat baru.") else devices.joinToString("\n"))
    } catch (_: SecurityException) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Izin Perangkat sekitar diperlukan"), Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun HelpFeedbackPage(onBack: () -> Unit, onOpenGuide: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("Help & Feedback", onBack)

        MenuRow(
            Icons.Outlined.Description,
            "How-To's",
            "Pelajari cara memakai fitur MaYlove Launcher",
            onClick = onOpenGuide
        )

        MenuRow(
            Icons.Outlined.Lightbulb,
            "Request a feature",
            "Do you have an idea for MaYlove Launcher?"
        ) {
            openEmail(context, com.maylove.launcher.ui.localizedUiText("Feature request") + " \u2014 MaYlove Launcher", com.maylove.launcher.ui.localizedUiText("Describe your idea:\n\n"))
        }

        MenuRow(
            Icons.Outlined.BugReport,
            "Report a bug",
            "Is something not working as it should?"
        ) {
            openEmail(
                context,
                com.maylove.launcher.ui.localizedUiText("Bug report") + " \u2014 MaYlove Launcher ${BuildConfig.VERSION_NAME}",
                com.maylove.launcher.ui.localizedUiText("What happened?\n\nSteps to reproduce:\n1.\n2.\n\nDevice / Android version:\n") +
                    // Crash terakhir + alasan proses dimatikan sistem (OOM/ANR); hanya terkirim bila
                    // pengguna sendiri menekan kirim pada email ini.
                    com.maylove.launcher.diagnostics.CrashDiagnostics.report(context)
                        .takeIf { it.isNotBlank() }
                        ?.let { "\n\n--- Diagnostics ---\n$it" }
                        .orEmpty()
            )
        }

        Spacer(Modifier.height(20.dp))
        Text(
            "Do you need help with something else?",
            color = SettingsAccent,
            fontSize = 14.sp,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        MenuRow(
            Icons.AutoMirrored.Outlined.HelpOutline,
            "Help Page",
            "Panduan fitur, izin yang diminta, dan pemecahan masalah",
            onClick = onOpenGuide
        )

        MenuRow(
            Icons.Outlined.Email,
            "Contact our support",
            "Get in touch when facing individual or complex issues"
        ) {
            openEmail(context, com.maylove.launcher.ui.localizedUiText("Support") + " \u2014 MaYlove Launcher", "")
        }

        Spacer(Modifier.height(32.dp))
    }
}

internal fun shareApp(context: android.content.Context) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            com.maylove.launcher.ui.localizedUiText("Coba MaYlove Launcher: launcher Android minimalis dengan Flower App Drawer, favorit, dan tema.")
        )
    }
    try {
        context.startActivity(Intent.createChooser(send, com.maylove.launcher.ui.localizedUiText("Bagikan MaYlove Launcher")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak ada aplikasi untuk membagikan"), Toast.LENGTH_SHORT).show()
    }
}

private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

internal class GuideSection(val title: String, val body: String)

internal val GuideSections = listOf(
    GuideSection(
        "Home dan favorit",
        "Home menampilkan jam, tanggal, dan daftar favorit. Tahan sebuah aplikasi lalu pilih \u201cTambah ke favorit\u201d. " +
            "Favorit bisa dipindah naik/turun dari menu yang sama. Ketuk dua kali di area kosong untuk membuka semua aplikasi."
    ),
    GuideSection(
        "Pencarian",
        "Tombol pencarian di kanan atas Daftar Aplikasi membuka kotak pencarian. Hasil diurutkan: yang diawali kata kunci lebih dulu. " +
            "Dengan Smart Search aktif, ada baris \u201cCari di web\u201d di akhir hasil."
    ),
    GuideSection(
        "Menyembunyikan aplikasi",
        "Tahan aplikasi lalu pilih \u201cSembunyikan dari daftar\u201d. Untuk menampilkannya lagi: Settings > Productivity > Hide Apps, lalu ketuk aplikasinya."
    ),
    GuideSection(
        "Tema dan wallpaper",
        "Settings > Themes. Ready-Made menerapkan satu tema sekali ketuk. Edit Current Theme mengatur warna aksen, latar, redup, ikon, dan rata kanan; " +
            "tombol centang menyimpannya ke My Themes. Pilihan wallpaper membuat wallpaper sistem dari gradien. " +
            "Tema bisa dibagikan sebagai teks dan diimpor dari clipboard."
    ),
    GuideSection(
        "Izin dan akses opsional",
        "Semua izin bersifat opsional dan hanya diminta saat fitur terkait diaktifkan: " +
            "akses notifikasi (titik notifikasi, ringkasan, kartu media), izin kalender (Calendar Preview), " +
            "Usage access (saran dan urutan aplikasi, Usage Breaker), dan admin perangkat khusus kunci layar (Quick Lock)."
    ),
    GuideSection(
        "Backup dan pemulihan",
        "Settings > Backup & Restore menyimpan pengaturan, favorit, aplikasi tersembunyi, dan tema ke satu berkas JSON. " +
            "Widget tidak ikut dicadangkan karena hanya berlaku di perangkat asalnya."
    ),
    GuideSection(
        "Pemecahan masalah",
        "Titik notifikasi tidak muncul: pastikan Notification Access aktif. Jika Android menampilkan App was denied access, buka Info Aplikasi > menu ⋮ > Allow restricted settings, lalu aktifkan Notification Access. " +
            "Quick Lock tidak bekerja: aktifkan lagi izin admin perangkat. " +
            "Tampilan terasa macet: Settings > Advanced > Restart MaYlove Launcher."
    )
)

@Composable
internal fun GuidePage(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("User Guide", onBack)
        GuideSections.forEach { section ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SettingsCardSoft)
                    .padding(16.dp)
            ) {
                Text(section.title, color = SettingsAccent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(section.body, color = SettingsText, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
internal fun HiddenAppsPage(hiddenApps: List<AppInfo>, onUnhide: (String) -> Unit, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("Hide Apps", onBack)
        if (hiddenApps.isEmpty()) {
            Text(
                "Belum ada aplikasi tersembunyi.\n\nTahan sebuah aplikasi di Home atau All Apps, lalu pilih \u201cSembunyikan dari daftar\u201d.",
                color = SettingsMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            hiddenApps.forEach { app ->
                key(app.packageName) {
                    MenuRow(Icons.Outlined.VisibilityOff, app.label, "Ketuk untuk menampilkan kembali", translateTitle = false) {
                        onUnhide(app.packageName)
                    }
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
internal fun BackupPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            // JSON serialization and document-provider I/O can be slow; keep both off the UI thread.
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val backup = BackupManager.export(appContext).toByteArray(Charsets.UTF_8)
                        appContext.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                            output.write(backup)
                            output.flush()
                        } ?: error("Tidak dapat membuka berkas tujuan")
                    }.isSuccess
                }
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText(if (ok) "Cadangan disimpan" else "Gagal menyimpan cadangan"), Toast.LENGTH_SHORT).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            // Reading, parsing, validation and SharedPreferences commits stay off the main thread.
            scope.launch {
                val restored = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = appContext.contentResolver.openInputStream(uri)?.use {
                            BackupManager.readBackupText(it)
                        }
                        text != null && BackupManager.import(appContext, text)
                    }.getOrDefault(false)
                }
                if (restored) {
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Cadangan dipulihkan"), Toast.LENGTH_SHORT).show()
                    // Recreate on the main thread so every screen reloads restored settings.
                    context.findActivity()?.recreate()
                } else {
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Berkas cadangan tidak valid"), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("Backup & Restore", onBack)
        Text(
            "Cadangan berisi pengaturan, favorit, aplikasi tersembunyi, folder aplikasi, dan tema. Widget tidak ikut karena hanya berlaku di perangkat ini. " +
                "Memulihkan akan menimpa pengaturan saat ini.",
            color = SettingsMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        MenuRow(Icons.Outlined.Save, "Buat cadangan", "Simpan ke berkas JSON di penyimpanan pilihanmu") {
            exportLauncher.launch("maylove-backup.json")
        }
        MenuRow(Icons.Outlined.Download, "Pulihkan dari berkas", "Pilih berkas cadangan MaYlove Launcher") {
            importLauncher.launch(arrayOf("application/json", "text/*", "application/octet-stream"))
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
internal fun InfoDialog(title: String, text: String, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Tutup", color = SettingsAccent) }
        },
        title = { Text(title, color = SettingsText) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(text, color = SettingsMuted, fontSize = 14.sp)
            }
        },
        containerColor = SettingsCard
    )
}

/** Hapus foto sementara kamera di cache (hanya berkas capture-*.jpg di folder camera/). */
private fun deleteCameraCaptures(context: android.content.Context) {
    File(context.cacheDir, "camera").listFiles()?.forEach { file ->
        if (file.isFile && file.name.startsWith("capture-")) file.delete()
    }
}

internal fun openEmail(context: android.content.Context, subject: String, body: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@maylove.app")
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
            }
        )
    } catch (_: Exception) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("No email app found"), Toast.LENGTH_SHORT).show()
    }
}

/** Tampilkan menu "Permissions & Device Features" di halaman Advanced. Sengaja dimatikan. */
internal const val SHOW_DEVICE_FEATURES_MENU = false

/**
 * Menu "Permissions & Device Features": kamera, input suara, perangkat Bluetooth, dan dialer.
 *
 * Tidak lagi ditampilkan di halaman Advanced ([SHOW_DEVICE_FEATURES_MENU] = false), tetapi seluruh
 * logikanya (izin, FileProvider, launcher hasil, dialog) tetap ada. Dengan flag mati, composable ini
 * tidak dikomposisi sehingga tidak ada launcher/state yang didaftarkan sia-sia. Untuk menampilkannya
 * lagi cukup ubah flag, atau panggil fungsi ini dari halaman lain di dalam Column.
 */
@Composable
internal fun DeviceFeaturesSection(settings: LauncherSettings) {
    val context = LocalContext.current
    var capturedPhoto by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var cameraCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var bluetoothDialog by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    // Full-resolution capture via system camera (TakePicture), not the thumbnail-only preview API.
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = cameraCaptureUri
        cameraCaptureUri = null
        // Decode foto penuh (puluhan MB) dan hapus berkas sementaranya di thread I/O. Sebelumnya
        // dijalankan di main thread dan berkas capture-*.jpg menumpuk di cache selamanya.
        scope.launch {
            val bitmap = if (success && uri != null) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        // Pratinjau di dialog tidak butuh resolusi sensor; 2048 px menghemat heap.
                        WallpaperImageStore.decodeOrientedBitmap(context, uri, maxEdge = 2048)
                    }.getOrNull()
                }
            } else null
            withContext(Dispatchers.IO) { deleteCameraCaptures(context) }
            if (bitmap != null) capturedPhoto = bitmap
            else Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Kamera dibatalkan atau tidak tersedia"), Toast.LENGTH_SHORT).show()
        }
    }
    val cameraSaveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/jpeg")) { uri ->
        val photo = capturedPhoto
        if (uri != null && photo != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { output ->
                            photo.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, output)
                        } == true
                    }.getOrDefault(false)
                }
                Toast.makeText(
                    context,
                    com.maylove.launcher.ui.localizedUiText(if (saved) "Foto berhasil disimpan" else "Foto gagal disimpan"),
                    Toast.LENGTH_SHORT
                ).show()
                if (saved) capturedPhoto = null
            }
        }
    }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (result.resultCode == android.app.Activity.RESULT_OK && !spoken.isNullOrBlank()) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Terdengar: ") + spoken, Toast.LENGTH_LONG).show()
        }
    }
    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) showPairedBluetoothDevices(context) { bluetoothDialog = it }
        else Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Izin Perangkat sekitar ditolak"), Toast.LENGTH_SHORT).show()
    }
        SectionHeader("Permissions & Device Features")
        MenuRow(Icons.Outlined.CameraAlt, "Camera", "Ambil foto menggunakan aplikasi kamera perangkat") {
            try {
                deleteCameraCaptures(context)
                val dir = File(context.cacheDir, "camera").apply { mkdirs() }
                val file = File(dir, "capture-${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    context.packageName + ".fileprovider",
                    file
                )
                cameraCaptureUri = uri
                cameraLauncher.launch(uri)
            } catch (_: Exception) {
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Aplikasi kamera tidak tersedia"), Toast.LENGTH_SHORT).show()
            }
        }
        MenuRow(Icons.Outlined.Mic, "Voice Input", "Ucapkan kata atau perintah melalui pengenal suara Android") {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (settings.appLanguage == "id") "id-ID" else "en-US")
                putExtra(RecognizerIntent.EXTRA_PROMPT, if (settings.appLanguage == "id") "Silakan berbicara" else "Speak now")
            }
            try { voiceLauncher.launch(intent) }
            catch (_: Exception) { Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Aplikasi pengenal suara tidak tersedia"), Toast.LENGTH_SHORT).show() }
        }
        MenuRow(Icons.Outlined.Bluetooth, "Nearby Devices", "Lihat perangkat Bluetooth yang sudah dipasangkan") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
            ) {
                bluetoothPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                showPairedBluetoothDevices(context) { bluetoothDialog = it }
            }
        }
        MenuRow(Icons.Outlined.Call, "Phone", "Buka dialer untuk memasukkan nomor dan menelepon") {
            try { context.startActivity(Intent(Intent.ACTION_DIAL)) }
            catch (_: Exception) { Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Aplikasi telepon tidak tersedia"), Toast.LENGTH_SHORT).show() }
        }


    capturedPhoto?.let { photo ->
        AlertDialog(
            onDismissRequest = { capturedPhoto = null },
            title = { Text("Foto dari kamera") },
            text = {
                Image(
                    bitmap = photo.asImageBitmap(),
                    contentDescription = "Foto hasil kamera",
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                    contentScale = ContentScale.Fit
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    cameraSaveLauncher.launch("MaYlove-${System.currentTimeMillis()}.jpg")
                }) { Text("Simpan foto") }
            },
            dismissButton = { TextButton(onClick = { capturedPhoto = null }) { Text("Tutup") } }
        )
    }
    bluetoothDialog?.let { devices ->
        AlertDialog(
            onDismissRequest = { bluetoothDialog = null },
            title = { Text("Perangkat Bluetooth") },
            text = { Text(devices) },
            confirmButton = { TextButton(onClick = { bluetoothDialog = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = {
                bluetoothDialog = null
                try { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } catch (_: Exception) { }
            }) { Text("Pengaturan Bluetooth") } }
        )
    }
}

@Composable
internal fun AdvancedPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onOpenHomeSettings: () -> Unit
) {
    val context = LocalContext.current
    var showOwnerNameDialog by remember { mutableStateOf(false) }
    var ownerNameDraft by remember(settings.ownerName) { mutableStateOf(settings.ownerName) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp)
    ) {
        SubPageHeader("Advanced", onBack)

        SectionHeader("Personalization")
        MenuRow(
            Icons.Outlined.Edit,
            "Owner name & greeting",
            if (settings.ownerName.isBlank()) {
                "Set the name shown with the time greeting on Home"
            } else {
                "Greeting for ${settings.ownerName}"
            }
        ) {
            ownerNameDraft = settings.ownerName
            showOwnerNameDialog = true
        }

        if (SHOW_DEVICE_FEATURES_MENU) DeviceFeaturesSection(settings)

        SectionHeader("Language")
        MenuRow(
            Icons.Outlined.Description,
            "App Language",
            if (settings.appLanguage == "id") "Bahasa Indonesia · tap to switch" else "English · tap to switch"
        ) {
            settings.updateAppLanguage(if (settings.appLanguage == "id") "en" else "id")
        }

        SectionHeader("Display")
        ToggleRow(
            Icons.Outlined.Apps,
            "App icons",
            "Show icons in the All Apps list",
            checked = settings.showIcons,
            onChange = { settings.updateShowIcons(it) }
        )
        ToggleRow(
            Icons.Outlined.Home,
            "Right-align Home",
            "Clock, date, and favorites align to the right",
            checked = settings.alignEnd,
            onChange = { settings.updateAlignEnd(it) }
        )
        ToggleRow(
            Icons.Outlined.Visibility,
            "Reduce motion",
            "Turn off heavy parallax and animations for accessibility or weaker devices",
            checked = settings.reduceMotion,
            onChange = { settings.updateReduceMotion(it) }
        )
        TextSizeRow(settings)

        SectionHeader("System")
        MenuRow(
            Icons.Outlined.Home,
            "Change Default Launcher",
            "Open Android home-app settings"
        ) { onOpenHomeSettings() }

        MenuRow(
            Icons.Outlined.Refresh,
            "Restart MaYlove Launcher",
            "Close and reopen the launcher process"
        ) {
            try {
                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                if (launch != null) {
                    launch.addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                    )
                    context.startActivity(launch)
                }
            } catch (_: Exception) {
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Restart failed"), Toast.LENGTH_SHORT).show()
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showOwnerNameDialog) {
        AlertDialog(
            onDismissRequest = { showOwnerNameDialog = false },
            title = { Text("Owner name", color = SettingsText) },
            text = {
                Column {
                    Text(
                        "This name appears with the time-based greeting on Home.",
                        color = SettingsMuted,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = ownerNameDraft,
                        onValueChange = { ownerNameDraft = it.take(40) },
                        singleLine = true,
                        label = { Text("Owner name") },
                        placeholder = { Text("Example: Azka") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    settings.updateOwnerName(ownerNameDraft)
                    showOwnerNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showOwnerNameDialog = false }) { Text("Cancel") }
            },
            containerColor = SettingsCard,
            titleContentColor = SettingsText,
            textContentColor = SettingsMuted
        )
    }
}

@Composable
internal fun TextLink(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = SettingsText,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp)
    )
}

// ---- shared ----

@Composable
internal fun RoundBack(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(PinkBtn)
            .clickable(onClick = onBack),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = PinkBtnDark, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun SubPageHeader(title: String, onBack: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 20.dp)
    ) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = SettingsText,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(28.dp)
                .clickable(onClick = onBack)
                .padding(2.dp)
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(20.dp))
                .background(SettingsPill)
                .padding(horizontal = 28.dp, vertical = 10.dp)
        ) {
            Text(title, color = SettingsText, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
internal fun SectionHeader(text: String) {
    Text(
        text,
        color = SettingsAccent,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp, start = 4.dp)
    )
}


@Composable
internal fun NavSectionLabel(text: String) {
    Text(
        text,
        color = SettingsMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
internal fun NavCard(content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SettingsCard)
            .border(1.dp, Color(0x22FF9EC8), RoundedCornerShape(22.dp))
            .padding(vertical = 4.dp)
    ) {
        content()
    }
}

@Composable
internal fun NavDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 62.dp, end = 16.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.06f))
    )
}

@Composable
internal fun NavItem(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (accent) Color(0x33FF9EC8) else Color(0x18FFFFFF)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (accent) SettingsAccent else SettingsText,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = if (accent) SettingsAccent else SettingsText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = SettingsMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SettingsMuted.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun MenuRow(icon: ImageVector, title: String, subtitle: String?, translateTitle: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = SettingsText, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(20.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 17.sp, translate = translateTitle)
            if (subtitle != null) {
                Text(subtitle, color = SettingsMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
internal fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (enabled) Color(0x18FFFFFF) else Color(0x10FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = if (enabled) SettingsText else SettingsMuted, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = if (enabled) SettingsText else SettingsMuted, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp), lineHeight = 16.sp)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SwitchThumb,
                checkedTrackColor = SwitchTrackOn,
                uncheckedThumbColor = SwitchThumb.copy(alpha = 0.85f),
                uncheckedTrackColor = SwitchTrackOff,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
internal fun NavRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    // Non-null untuk baris izin: tampilkan lencana status yang jelas.
    granted: Boolean? = null,
    onClick: () -> Unit
) {
    val grantedColor = Color(0xFF4ADE80)
    // Productivity actions are rendered as clearly visible, full-width buttons.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SettingsCardSoft)
            .then(
                if (granted == true) Modifier.border(1.dp, grantedColor, RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(SettingsPill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (granted == true) Icons.Outlined.CheckCircle else icon,
                null,
                tint = if (granted == true) grantedColor else SettingsAccent,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                // Tinggi tetap dua baris agar posisi tombol tidak bergeser saat status berubah.
                Text(
                    subtitle, color = SettingsMuted, fontSize = 12.sp, lineHeight = 17.sp,
                    minLines = if (granted != null) 2 else 1, modifier = Modifier.padding(top = 3.dp)
                )
            }
        }
        if (granted != null) {
            // Warna gelap di atas pil terang tetap solid (lihat ui/Text).
            Text(
                if (granted) "Allowed" else "Allow",
                color = Color(0xFF0B0614),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .width(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (granted) grantedColor else SettingsAccent)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        if (granted == null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = SettingsMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

internal fun safeStart(context: android.content.Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Cannot open settings"), Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun TextSizeRow(settings: LauncherSettings) {
    val options = listOf("Kecil" to 0.9f, "Normal" to 1f, "Besar" to 1.15f)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.TextFields, null, tint = SettingsText, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text("Ukuran teks", color = SettingsText, fontSize = 15.sp, modifier = Modifier.weight(1f))
        options.forEach { (name, value) ->
            val selected = kotlin.math.abs(settings.textScale - value) < 0.01f
            Text(
                name,
                color = if (selected) PinkBtnDark else SettingsText,
                fontSize = 12.sp,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) PinkBtn else SettingsPill)
                    .clickable { settings.updateTextScale(value) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
internal fun FlowerPetalSettingsPage(
    settings: LauncherSettings,
    onBack: () -> Unit
) {
    val styles = listOf(
        0 to "Gentle",
        1 to "Bouncy",
        2 to "Snappy",
        3 to "Dramatic"
    )
    val speeds = listOf(
        "Lambat" to 0.7f,
        "Normal" to 1f,
        "Cepat" to 1.35f
    )
    val staggers = listOf(
        "Off" to 0f,
        "Sedang" to 0.45f,
        "Penuh" to 1f
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("Animasi kelopak", onBack)

        Text(
            "Atur cara bunga mekar di App Drawer. Perubahan langsung terasa saat kamu buka daftar aplikasi.",
            color = SettingsMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        SectionHeader("Gaya mekar")
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            styles.forEach { (id, name) ->
                val selected = settings.petalStyle == id
                Text(
                    name,
                    color = if (selected) PinkBtnDark else SettingsText,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) PinkBtn else SettingsPill)
                        .clickable { settings.updatePetalStyle(id) }
                        .padding(vertical = 10.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
        Text(
            when (settings.petalStyle) {
                0 -> "Halus, tanpa overshoot — nyaman di mata."
                2 -> "Cepat dan tajam — responsif."
                3 -> "Unfurl lebar + overshoot kuat — teatrikal."
                else -> "Pegas lembut dengan sedikit pantulan."
            },
            color = SettingsMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        SectionHeader("Kecepatan")
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            speeds.forEach { (name, value) ->
                val selected = kotlin.math.abs(settings.petalSpeed - value) < 0.05f
                Text(
                    name,
                    color = if (selected) PinkBtnDark else SettingsText,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) PinkBtn else SettingsPill)
                        .clickable { settings.updatePetalSpeed(value) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        SectionHeader("Stagger (berjenjang)")
        Row(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            staggers.forEach { (name, value) ->
                val selected = kotlin.math.abs(settings.petalStagger - value) < 0.05f
                Text(
                    name,
                    color = if (selected) PinkBtnDark else SettingsText,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) PinkBtn else SettingsPill)
                        .clickable { settings.updatePetalStagger(value) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
        Text(
            "Ring dalam mekar dulu, ring luar menyusul.",
            color = SettingsMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        SectionHeader("Efek")
        ToggleRow(
            Icons.Outlined.Refresh,
            "Auto-bloom saat buka",
            "Kelopak mekar otomatis saat App Drawer dibuka",
            checked = settings.petalAutoBloom,
            onChange = { settings.updatePetalAutoBloom(it) }
        )
        ToggleRow(
            Icons.Outlined.ScreenRotation,
            "Unfurl (putar kelopak)",
            "Kelopak berputar dari posisi terlipat saat mekar",
            checked = settings.petalFold,
            onChange = { settings.updatePetalFold(it) }
        )
        ToggleRow(
            Icons.Outlined.PlayArrow,
            "Idle sway",
            "Goyang pelan setelah mekar penuh (perangkat kencang)",
            checked = settings.petalSway,
            onChange = { settings.updatePetalSway(it) }
        )
        ToggleRow(
            Icons.Outlined.Lightbulb,
            "Ripple energi",
            "Gelombang holografik saat bunga mekar",
            checked = settings.petalRipple,
            onChange = { settings.updatePetalRipple(it) }
        )

        Spacer(Modifier.height(28.dp))
    }
}
