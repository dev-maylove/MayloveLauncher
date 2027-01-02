package com.maylove.launcher.launcher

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
import com.maylove.launcher.settings.DEFAULT_ACCENT
import com.maylove.launcher.settings.AccentChoices
import com.maylove.launcher.settings.matchesLive
import com.maylove.launcher.settings.dimLabel
import com.maylove.launcher.usage.UsageRepository
import com.maylove.launcher.system.QuickLock
import com.maylove.launcher.backup.BackupManager
import com.maylove.launcher.apps.AppInfo
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.pm.PackageManager
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.ComponentName
import android.app.WallpaperManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material3.Icon
import android.graphics.BitmapFactory
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.TextButton
import androidx.compose.material3.Slider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.BuildConfig
import com.maylove.launcher.settings.LauncherSettings
import com.maylove.launcher.ui.LegalDocuments
import com.maylove.launcher.notifications.LauncherNotificationListener

@Composable
internal fun AboutPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onOpenAppInfo: () -> Unit = {}
) {
    val context = LocalContext.current
    var dialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    val isId = settings.appLanguage == "id"
    val title = if (isId) "Tentang MaYlove" else "About MaYlove"
    val description = if (isId) {
        "Pengalaman Android yang lebih personal, dirancang dengan sentuhan elegan dan interaksi yang terasa alami."
    } else {
        "A more personal Android experience, shaped by elegant design and interactions that feel natural."
    }
    val changelogBody = "MaYlove Launcher ${BuildConfig.VERSION_NAME}\n\n" + if (isId) {
        "1.6.3\n" +
            "• Penyamaan nomor versi di seluruh aplikasi (About, Kebijakan Privasi, build)\n" +
            "• Penguatan null-safety pada pratinjau wallpaper dan restore cadangan\n" +
            "• Perbaikan smart-cast kalender Home\n\n" +
            "1.6.0 – 1.6.2\n" +
            "• Popup notifikasi di atas aplikasi lain (opsional)\n" +
            "• Tombol Akses Notifikasi menampilkan status dengan jelas\n" +
            "• Pratinjau notifikasi langsung mengikuti pengaturan\n" +
            "• Terjemahan halaman Produktivitas dilengkapi\n" +
            "• Kebijakan Privasi diperbarui\n" +
            "• Izin yang tidak dipakai dihapus"
    } else {
        "1.6.3\n" +
            "• Unified version number across the app (About, Privacy Policy, build)\n" +
            "• Stronger null-safety for wallpaper preview and backup restore\n" +
            "• Safer Home calendar smart-cast handling\n\n" +
            "1.6.0 – 1.6.2\n" +
            "• Optional notification popup over other apps\n" +
            "• Notification Access button shows its status clearly\n" +
            "• Notification preview setting applies immediately\n" +
            "• More complete Productivity translations\n" +
            "• Updated Privacy Policy\n" +
            "• Removed unused permissions"
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        SubPageHeader(title, onBack)

        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF17142B), Color(0xFF252047), Color(0xFF321B42))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(30.dp))
                .padding(horizontal = 22.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(id = com.maylove.launcher.R.drawable.ic_launcher_art),
                    contentDescription = "MaYlove Launcher logo",
                    modifier = Modifier.size(116.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "MaYlove Launcher",
                    color = SettingsText,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Beyond the Ordinary. Designed to Feel Different.",
                    color = SettingsAccent,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 7.dp)
                )
                Text(
                    description,
                    color = SettingsMuted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Box(
                    Modifier
                        .padding(top = 18.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(30.dp))
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        (if (isId) "VERSI " else "VERSION ") + BuildConfig.VERSION_NAME,
                        color = SettingsText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionHeader(if (isId) "IDENTITAS APLIKASI" else "APP IDENTITY")
        NavCard {
            AboutInfoRow(if (isId) "Nama aplikasi" else "App name", "MaYlove Launcher")
            NavDivider()
            AboutInfoRow(if (isId) "Versi" else "Version", BuildConfig.VERSION_NAME)
            NavDivider()
            AboutInfoRow("Version code", BuildConfig.VERSION_CODE.toString())
            NavDivider()
            AboutInfoRow("Package ID", BuildConfig.APPLICATION_ID)
            NavDivider()
            AboutInfoRow(if (isId) "Android minimum" else "Minimum Android", "Android 8.0 (API 26)")
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(if (isId) "FILOSOFI DESAIN" else "DESIGN PHILOSOPHY")
        NavCard {
            AboutFeatureRow("Organic", if (isId) "Bentuk lembut dan komposisi yang terasa alami." else "Soft forms and naturally balanced composition.")
            NavDivider()
            AboutFeatureRow("Liquid", if (isId) "Gerakan dan transisi yang mengalir." else "Fluid motion and expressive transitions.")
            NavDivider()
            AboutFeatureRow("Glass", if (isId) "Lapisan transparan, refleksi, dan kedalaman visual." else "Transparent layers, reflections, and visual depth.")
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(if (isId) "VERSI & PERANGKAT" else "VERSION & DEVICE")
        NavCard {
            NavItem(
                icon = Icons.Outlined.Info,
                title = "App Info",
                subtitle = "Version ${BuildConfig.VERSION_NAME} · system app details",
                onClick = onOpenAppInfo
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Description,
                title = "Changelog",
                subtitle = if (isId) "Ringkasan perubahan versi ini" else "Summary of changes in this version",
                onClick = {
                    dialog = (if (isId) "Riwayat Perubahan" else "Changelog") to changelogBody
                }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Delete,
                title = "Uninstall launcher",
                subtitle = if (isId) "Hapus MaYlove dari perangkat" else "Remove MaYlove from this device",
                onClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_DELETE).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    } catch (_: Exception) {
                        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Cannot open uninstall"), Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(if (isId) "INFORMASI & LEGAL" else "INFORMATION & LEGAL")
        NavCard {
            NavItem(
                icon = Icons.Outlined.Description,
                title = if (isId) "Kebijakan Privasi" else "Privacy Policy",
                subtitle = if (isId) "Cara aplikasi menangani data dan izin" else "How the app handles data and permissions",
                onClick = { dialog = (if (isId) "Kebijakan Privasi" else "Privacy Policy") to LegalDocuments.privacy(settings.appLanguage) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Description,
                title = if (isId) "Syarat & Ketentuan" else "Terms & Conditions",
                subtitle = if (isId) "Ketentuan penggunaan aplikasi" else "Terms governing use of the application",
                onClick = { dialog = (if (isId) "Syarat & Ketentuan" else "Terms & Conditions") to LegalDocuments.terms(settings.appLanguage) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Info,
                title = if (isId) "Lisensi Open Source" else "Open Source Licenses",
                subtitle = if (isId) "Lisensi dan pemberitahuan komponen pihak ketiga" else "Licenses and notices for third-party components",
                onClick = { dialog = (if (isId) "Lisensi Open Source" else "Open Source Licenses & Notices") to LegalDocuments.licenses(settings.appLanguage) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Lock,
                title = "Privacy Settings",
                subtitle = if (isId) "Buka pengaturan privasi sistem Android" else "Open Android system privacy settings",
                onClick = {
                    try {
                        context.startActivity(Intent(Settings.ACTION_PRIVACY_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Privacy settings unavailable"), Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        Spacer(Modifier.height(22.dp))
        SectionHeader(if (isId) "PROYEK" else "PROJECT")
        NavCard {
            NavItem(
                icon = Icons.Outlined.Groups,
                title = "GitHub",
                subtitle = "github.com/dev-maylove/MayloveLauncher",
                onClick = {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/dev-maylove/MayloveLauncher")))
                    } catch (_: Exception) {
                        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Cannot open link"), Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        Text(
            "© ${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)} MaYlove Launcher",
            color = SettingsMuted.copy(alpha = 0.65f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 30.dp)
        )
    }

    dialog?.let { (dialogTitle, body) -> InfoDialog(dialogTitle, body) { dialog = null } }
}

@Composable
internal fun AboutInfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = SettingsMuted, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(value, color = SettingsText, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
    }
}

@Composable
internal fun AboutFeatureRow(name: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp)) {
        Text(name, color = SettingsAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(detail, color = SettingsMuted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
internal fun ThemesHubPage(onBack: () -> Unit, onOpen: (SettingsPage) -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 32.dp)
    ) {
        SubPageHeader("Themes", onBack)

        // Premium brand strip under the header
        Box(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 22.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0x33FF9EC8),
                            Color(0x228B5CF6),
                            Color(0x22FF9EC8)
                        )
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column {
                Text(
                    "Design your Home",
                    color = SettingsText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Colors, wallpaper, and flower drawer motion",
                    color = SettingsMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 3.dp),
                    lineHeight = 16.sp
                )
            }
        }

        NavSectionLabel("STUDIO")
        NavCard {
            NavItem(
                icon = Icons.Outlined.Edit,
                title = "Theme Studio",
                subtitle = "Fine-tune accent, background, and dim live",
                accent = true,
                onClick = { onOpen(SettingsPage.ThemesEdit) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Folder,
                title = "My Themes",
                subtitle = "Saved creations and imported themes",
                onClick = { onOpen(SettingsPage.ThemesMy) }
            )
        }

        Spacer(Modifier.height(18.dp))
        NavSectionLabel("GALLERY")
        NavCard {
            NavItem(
                icon = Icons.Outlined.Brush,
                title = "Ready-Made Themes",
                subtitle = "Handcrafted looks — preview and apply",
                onClick = { onOpen(SettingsPage.ThemesReady) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Share & Import",
                subtitle = "Send a theme or paste one you received",
                onClick = { onOpen(SettingsPage.ThemesCommunity) }
            )
        }

        Spacer(Modifier.height(18.dp))
        NavSectionLabel("MOTION")
        NavCard {
            NavItem(
                icon = Icons.Outlined.StarOutline,
                title = "Flower animations",
                subtitle = "Bloom style, speed, stagger, and ripple",
                onClick = { onOpen(SettingsPage.FlowerPetal) }
            )
        }
    }
}

// ---- My Themes empty state ----

@Composable
internal fun MyThemesEmpty(
    onBack: () -> Unit,
    onOpenStudio: (() -> Unit)? = null
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubPageHeader("My Themes", onBack)
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy((-18).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniPhonePreview(Color(0xFFE07A4A), Modifier.width(86.dp).height(156.dp))
            MiniPhonePreview(Color(0xFF6BA3D4), Modifier.width(104.dp).height(186.dp))
            MiniPhonePreview(Color(0xFF5BB8A0), Modifier.width(86.dp).height(156.dp))
        }
        Spacer(Modifier.height(28.dp))
        Text("Nothing here yet", color = SettingsText, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "Save a theme from Theme Studio or import one from a friend.\nYour collection will appear here.",
            color = SettingsMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 12.dp, bottom = 24.dp)
        )
        if (onOpenStudio != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFFFB6D9), Color(0xFFFF9EC8), Color(0xFFE8A0FF))
                        )
                    )
                    .clickable(onClick = onOpenStudio)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Open Theme Studio",
                    color = PinkBtnDark,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        Box(
            Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(SettingsCardSoft)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                "Open Theme Studio from the Themes menu to design and save your first look.",
                color = SettingsMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
internal fun MiniPhonePreview(bg: Color, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
    ) {
        Column(Modifier.padding(12.dp)) {
            Text("12:00", color = Color.White.copy(0.92f), fontSize = 15.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(10.dp))
            repeat(3) {
                Box(
                    Modifier
                        .padding(vertical = 3.dp)
                        .fillMaxWidth(0.72f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(0.32f))
                )
            }
        }
    }
}

@Composable
internal fun MyThemesPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onOpenStudio: (() -> Unit)? = null
) {
    val context = LocalContext.current
    if (settings.myThemes.isEmpty()) {
        MyThemesEmpty(onBack, onOpenStudio)
        return
    }
    val ordered = settings.orderedMyThemes()
    // Wallpaper under every list card is costly; show it on the first few only (cache is shared).
    val wallpaperPreviewLimit = 1
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
    ) {
        SubPageHeader("My Themes", onBack)
        Text(
            "${settings.myThemes.size} saved · tap Apply to use on Home",
            color = SettingsMuted,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 20.dp)
        )
        ordered.forEachIndexed { index, t ->
            key(t.id) {
                val isApplied = t.matchesLive(settings) || t.id == settings.lastAppliedThemeId
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(SettingsCard)
                        .border(
                            1.dp,
                            if (isApplied) Color(0x66FF9EC8) else Color(0x22FF9EC8),
                            RoundedCornerShape(24.dp)
                        )
                        .padding(14.dp)
                ) {
                    ThemePreview(
                        spec = t,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.55f)
                            .clip(RoundedCornerShape(16.dp)),
                        alignEnd = settings.alignEnd,
                        showIcons = settings.showIcons,
                        animate = false,
                        // Cap full wallpaper compositing for long lists (perf #9).
                        settings = if (index < wallpaperPreviewLimit) settings else null
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    translate = false,
                                    text = t.name,
                                    color = SettingsText,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (t.pinned) {
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Pinned",
                                        color = PinkBtnDark,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(PinkBtn.copy(alpha = 0.9f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (isApplied) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Currently applied",
                                        color = SettingsAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            Text(
                                "Accent & background saved",
                                color = SettingsMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "Apply",
                            color = PinkBtnDark,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(PinkBtn)
                                .clickable {
                                    settings.applyTheme(t)
                                    Toast.makeText(
                                        context,
                                        com.maylove.launcher.ui.localizedFormat("Theme \"%s\" applied", t.name),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                        Text(
                            "Duplicate",
                            color = SettingsText,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(SettingsPill)
                                .clickable {
                                    val copy = settings.duplicateTheme(t.id)
                                    if (copy != null) {
                                        Toast.makeText(
                                            context,
                                            com.maylove.launcher.ui.localizedUiText("Theme duplicated"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                        Text(
                            if (t.pinned) "Unpin" else "Pin",
                            color = SettingsText,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(SettingsPill)
                                .clickable {
                                    settings.togglePinTheme(t.id)
                                    Toast.makeText(
                                        context,
                                        com.maylove.launcher.ui.localizedUiText(
                                            if (!t.pinned) "Theme pinned" else "Theme unpinned"
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "Delete",
                            color = SettingsMuted,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { settings.deleteTheme(t.id) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

// ---- Ready-made theme apply preview ----

@Composable
internal fun ReadyMadeThemesPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onApplied: (ThemeSpec) -> Unit
) {
    var selected by remember { mutableStateOf(0) }
    val theme = ReadyThemes[selected]
    val motion = LocalAdaptiveMotion.current
    val reducePreviewMotion = motion.tier == "reduced" || motion.tier == "efficient"
    val enterMs = if (reducePreviewMotion) 90 else (200 * motion.durationScale).toInt().coerceIn(120, 220)
    val exitMs = if (reducePreviewMotion) 60 else (140 * motion.durationScale).toInt().coerceIn(80, 160)

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubPageHeader("Ready-Made Themes", onBack)

        // Hero frame: phone preview inside a glass card
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SettingsCard)
                .border(1.dp, Color(0x33FF9EC8), RoundedCornerShape(28.dp))
                .padding(horizontal = 18.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedContent(
                    targetState = theme,
                    transitionSpec = {
                        (fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(exitMs, easing = FastOutSlowInEasing)))
                    },
                    label = "ready-theme-preview",
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(0.52f)
                ) { animatedTheme ->
                    ThemePreview(
                        spec = animatedTheme,
                        modifier = Modifier.fillMaxSize(),
                        alignEnd = settings.alignEnd,
                        showIcons = settings.showIcons,
                        animate = !reducePreviewMotion,
                        settings = settings
                    )
                }
                Spacer(Modifier.height(14.dp))
                // Theme identity row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(theme.accent))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        translate = false,
                        text = theme.name,
                        color = SettingsText,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    "Handcrafted palette · live preview",
                    color = SettingsMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        NavSectionLabel("CHOOSE A LOOK")
        // Swatch strip with selection ring, applied badge, short names
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SettingsCardSoft)
                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Top
        ) {
            ReadyThemes.forEachIndexed { i, t ->
                val isSelected = i == selected
                val isApplied = t.matchesLive(settings)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selected = i }
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    Box(
                        Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected || isApplied) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(
                                        2.dp,
                                        if (isApplied) SettingsAccent else Color.White.copy(alpha = 0.55f),
                                        CircleShape
                                    )
                            )
                        }
                        Box(
                            Modifier
                                .size(if (isSelected) 36.dp else 30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(t.top), Color(t.bottom))))
                                .border(
                                    1.dp,
                                    if (isSelected) Color.White.copy(alpha = 0.55f)
                                    else Color.White.copy(alpha = 0.22f),
                                    CircleShape
                                )
                        )
                        if (isApplied) {
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(PinkBtn)
                                    .border(1.dp, PinkBtnDark, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = "Currently applied",
                                    tint = PinkBtnDark,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                    }
                    Text(
                        translate = false,
                        text = t.name.substringBefore(" ").take(8),
                        color = if (isSelected) SettingsText else SettingsMuted,
                        fontSize = 9.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
        if (theme.matchesLive(settings)) {
            Text(
                "Currently applied",
                color = SettingsAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 10.dp)
            )
        }

        Spacer(Modifier.weight(1f))

        // Primary CTA
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFFB6D9), Color(0xFFFF9EC8), Color(0xFFE8A0FF))
                    )
                )
                .clickable {
                    settings.applyTheme(theme)
                    // Toast + navigation handled by caller (SettingsScreen.onApplied).
                    onApplied(theme)
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "Apply theme",
                    tint = PinkBtnDark,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Apply theme",
                    color = PinkBtnDark,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Text(
            "Applies to Home and All Apps instantly",
            color = SettingsMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

/**
 * Pratinjau Home dengan wallpaper (seperti di Home) + wash tema (aksen, gradien, redup).
 *
 * Static path (`animate=false` or reduced/efficient motion) never calls
 * [animateColorAsState] — list rows stay free of animation state objects.
 */
@Composable
internal fun ThemePreview(
    spec: ThemeSpec,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
    showIcons: Boolean = true,
    animate: Boolean = true,
    settings: LauncherSettings? = null
) {
    val motion = LocalAdaptiveMotion.current
    val useStatic = !animate || motion.tier == "reduced" || motion.tier == "efficient"
    if (useStatic) {
        ThemePreviewBody(
            accent = Color(spec.accent),
            topWash = Color(spec.top).copy(alpha = spec.dim),
            bottomWash = Color(spec.bottom).copy(alpha = spec.dim),
            modifier = modifier,
            alignEnd = alignEnd,
            showIcons = showIcons,
            settings = settings,
            wallpaperLite = true
        )
    } else {
        val animMs = (200 * motion.durationScale).toInt().coerceIn(120, 240)
        val colorSpec = tween<Color>(durationMillis = animMs, easing = FastOutSlowInEasing)
        val accent by animateColorAsState(Color(spec.accent), colorSpec, label = "theme-preview-accent")
        val topWash by animateColorAsState(
            Color(spec.top).copy(alpha = spec.dim), colorSpec, label = "theme-preview-top"
        )
        val bottomWash by animateColorAsState(
            Color(spec.bottom).copy(alpha = spec.dim), colorSpec, label = "theme-preview-bottom"
        )
        ThemePreviewBody(
            accent = accent,
            topWash = topWash,
            bottomWash = bottomWash,
            modifier = modifier,
            alignEnd = alignEnd,
            showIcons = showIcons,
            settings = settings,
            wallpaperLite = false
        )
    }
}

@Composable
private fun ThemePreviewBody(
    accent: Color,
    topWash: Color,
    bottomWash: Color,
    modifier: Modifier,
    alignEnd: Boolean,
    showIcons: Boolean,
    settings: LauncherSettings?,
    wallpaperLite: Boolean
) {
    val shape = RoundedCornerShape(26.dp)
    val phoneChrome = remember {
        Brush.verticalGradient(listOf(Color(0xFF2A2A3C), Color(0xFF12121A)))
    }
    val hasWallpaper = settings != null
    Box(
        modifier
            .clip(shape)
            .then(if (settings == null) Modifier.background(phoneChrome) else Modifier)
            .border(1.5.dp, Color.White.copy(alpha = 0.16f), shape)
    ) {
        if (settings != null) {
            StaticWallpaperLayer(
                settings = settings,
                modifier = Modifier.matchParentSize(),
                lite = wallpaperLite
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .drawWithCache {
                    val wash = Brush.verticalGradient(listOf(topWash, bottomWash))
                    val scrim = if (hasWallpaper) {
                        Brush.verticalGradient(
                            0f to Color(0x59000000),
                            0.28f to Color.Transparent,
                            0.72f to Color.Transparent,
                            1f to Color(0x66000000)
                        )
                    } else null
                    onDrawBehind {
                        drawRect(wash)
                        if (scrim != null) drawRect(scrim)
                    }
                }
        )
        val scale = (settings?.textScale ?: 1f).coerceIn(0.9f, 1.15f)
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 14.dp, top = 18.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
        ) {
            Text("9:41", color = Color.White, fontSize = (32f * scale).sp, fontWeight = FontWeight.Light)
            Text("Fri, Dec 4", color = Color.White.copy(0.72f), fontSize = (12f * scale).sp)
            Spacer(Modifier.height(12.dp))
            listOf("WhatsApp", "Chrome", "Camera", "Music").forEach { appName ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                    if (showIcons) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(accent.copy(alpha = 0.95f)))
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(appName, color = Color.White.copy(0.92f), fontSize = (13f * scale).sp)
                }
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            "ABCDE".forEach { c ->
                Text(
                    c.toString(),
                    color = if (c == 'C') accent else Color.White.copy(0.55f),
                    fontSize = if (c == 'C') (12f * scale).sp else (8f * scale).sp,
                    fontWeight = if (c == 'C') FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
internal fun CommunityThemesPage(settings: LauncherSettings, onBack: () -> Unit, onOpenGuide: () -> Unit) {
    val context = LocalContext.current
    var pendingImport by remember { mutableStateOf<ThemeSpec?>(null) }
    val liveSpec = remember(
        settings.themeAccent,
        settings.themeTop,
        settings.themeBottom,
        settings.themeDim
    ) {
        ThemeSpec(
            id = "live",
            name = "Current",
            accent = settings.themeAccent,
            top = settings.themeTop,
            bottom = settings.themeBottom,
            dim = settings.themeDim
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 32.dp)
    ) {
        SubPageHeader("Share & Import", onBack)

        // Live theme identity card
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0x28FF9EC8), Color(0x1A8B5CF6), Color(0x18FF9EC8))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ThemePreview(
                spec = liveSpec,
                modifier = Modifier
                    .width(72.dp)
                    .aspectRatio(0.55f)
                    .clip(RoundedCornerShape(12.dp)),
                alignEnd = settings.alignEnd,
                showIcons = settings.showIcons,
                animate = false,
                settings = settings
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Your live theme",
                    color = SettingsText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "Share as a code, or import a code from a friend into My Themes.",
                    color = SettingsMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(settings.themeAccent))
                    )
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(settings.themeTop), Color(settings.themeBottom))
                                )
                            )
                    )
                    Text(
                        "Accent · background",
                        color = SettingsMuted,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        NavSectionLabel("EXPORT")
        ShareActionCard(
            icon = Icons.Outlined.Share,
            title = "Share current theme",
            subtitle = "Send via messages, email, or any app",
            tintWell = Color(0x33FF9EC8),
            iconTint = SettingsAccent,
            onClick = {
                val text = settings.currentTheme("Tema ${settings.myThemes.size + 1}").toShareText()
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                try {
                    context.startActivity(Intent.createChooser(send, "Bagikan tema"))
                } catch (_: Exception) {
                    Toast.makeText(
                        context,
                        com.maylove.launcher.ui.localizedUiText("Tidak ada aplikasi untuk membagikan"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        ShareActionCard(
            icon = Icons.Outlined.Save,
            title = "Copy theme code",
            subtitle = "Copy to clipboard for pasting later",
            tintWell = Color(0x22FFFFFF),
            iconTint = SettingsText,
            onClick = {
                val text = settings.currentTheme("Tema ${settings.myThemes.size + 1}").toShareText()
                val clipboard =
                    context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("MaYlove Theme", text))
                val snippet = text.take(28) + if (text.length > 28) "…" else ""
                Toast.makeText(
                    context,
                    com.maylove.launcher.ui.localizedUiText("Theme code copied — paste it anywhere") +
                        "\n$snippet",
                    Toast.LENGTH_LONG
                ).show()
            }
        )

        Spacer(Modifier.height(22.dp))
        NavSectionLabel("IMPORT")
        // Primary import surface — confirm before adding
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SettingsCard)
                .border(1.dp, Color(0x44FF9EC8), RoundedCornerShape(22.dp))
                .clickable {
                    val clipboard =
                        context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip = clipboard.primaryClip
                    if (clip == null || clip.itemCount == 0) {
                        Toast.makeText(
                            context,
                            com.maylove.launcher.ui.localizedUiText("Clipboard is empty"),
                            Toast.LENGTH_SHORT
                        ).show()
                        return@clickable
                    }
                    val text = clip.getItemAt(0)?.coerceToText(context)?.toString()
                    val spec = parseShareText(text)
                    if (spec != null) {
                        pendingImport = spec
                    } else {
                        Toast.makeText(
                            context,
                            com.maylove.launcher.ui.localizedUiText("No valid theme in clipboard"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFFFB6D9), Color(0xFFE8A0FF))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Download,
                        contentDescription = null,
                        tint = PinkBtnDark,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Import from clipboard",
                        color = SettingsText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Paste a MaYlove theme code into My Themes",
                        color = SettingsMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 3.dp),
                        lineHeight = 16.sp
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = SettingsAccent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        NavSectionLabel("HELP")
        ShareActionCard(
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            title = "How themes work",
            subtitle = "Guide to sharing, importing, and saving",
            tintWell = Color(0x22FFFFFF),
            iconTint = SettingsText,
            onClick = onOpenGuide
        )

        Spacer(Modifier.height(16.dp))
        Text(
            "Theme codes start with maylove-theme: and can be sent as plain text.",
            color = SettingsMuted.copy(alpha = 0.75f),
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        )
    }

    pendingImport?.let { spec ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            containerColor = SettingsCard,
            title = { Text("Import this theme?", color = SettingsText) },
            text = {
                Column {
                    Text(
                        translate = false,
                        text = spec.name,
                        color = SettingsText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(12.dp))
                    ThemePreview(
                        spec = spec,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.6f)
                            .clip(RoundedCornerShape(16.dp)),
                        alignEnd = settings.alignEnd,
                        showIcons = settings.showIcons,
                        animate = false,
                        settings = settings
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    settings.addTheme(spec)
                    pendingImport = null
                    Toast.makeText(
                        context,
                        com.maylove.launcher.ui.localizedFormat("Theme \"%s\" added to My Themes", spec.name),
                        Toast.LENGTH_SHORT
                    ).show()
                }) { Text("Add to My Themes", color = SettingsAccent) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text("Cancel", color = SettingsMuted)
                }
            }
        )
    }
}

@Composable
private fun ShareActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tintWell: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SettingsCardSoft)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tintWell),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                color = SettingsMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 2.dp),
                lineHeight = 16.sp
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SettingsMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

// ---- Edit current theme (preview phone + toolbar) ----

@Composable
internal fun EditThemePage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onWallpaper: () -> Unit,
    onDone: (String) -> Unit
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var themeName by remember { mutableStateOf("Tema ${settings.myThemes.size + 1}") }
    // One-step undo for Theme Studio (colors only).
    var undoSnapshot by remember {
        mutableStateOf(
            ThemeSpec(
                id = "undo",
                name = "undo",
                accent = settings.themeAccent,
                top = settings.themeTop,
                bottom = settings.themeBottom,
                dim = settings.themeDim
            )
        )
    }
    fun pushUndo() {
        undoSnapshot = ThemeSpec(
            id = "undo",
            name = "undo",
            accent = settings.themeAccent,
            top = settings.themeTop,
            bottom = settings.themeBottom,
            dim = settings.themeDim
        )
    }
    // Read state fields so the preview recomposes while the user tunes colors.
    val spec = ThemeSpec(
        id = "preview",
        name = "Preview",
        accent = settings.themeAccent,
        top = settings.themeTop,
        bottom = settings.themeBottom,
        dim = settings.themeDim
    )
    val backgrounds = listOf(DEFAULT_TOP to DEFAULT_BOTTOM) + ReadyThemes.drop(1).map { it.top to it.bottom }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubPageHeader("Theme Studio", onBack)
        Text(
            "Live preview · changes apply as you edit",
            color = SettingsMuted,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
        )

        ThemePreview(
            spec = spec,
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .aspectRatio(0.52f),
            alignEnd = settings.alignEnd,
            showIcons = settings.showIcons,
            settings = settings
        )

        Spacer(Modifier.height(22.dp))
        EditLabel("Accent color")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccentChoices.forEach { color ->
                val selected = settings.themeAccent == color
                Box(
                    Modifier.size(42.dp).clip(CircleShape).clickable { pushUndo(); settings.updateThemeAccent(color) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(if (selected) 38.dp else 30.dp)
                            .clip(CircleShape)
                            .background(Color(color))
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                CircleShape
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        EditLabel("Background")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            backgrounds.forEach { (top, bottom) ->
                val selected = settings.themeTop == top && settings.themeBottom == bottom
                Box(
                    Modifier.size(42.dp).clip(CircleShape).clickable {
                        pushUndo()
                        settings.updateThemeBackground(top, bottom)
                        if (top != DEFAULT_TOP && settings.themeDim < 0.4f) settings.updateThemeDim(0.5f)
                    },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(if (selected) 38.dp else 30.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(top), Color(bottom))))
                            .border(
                                if (selected) 2.dp else 1.dp,
                                if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                CircleShape
                            )
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        EditLabel("Dim background")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("Light" to DEFAULT_DIM, "Medium" to 0.4f, "Dark" to 0.65f).forEach { (name, value) ->
                val selected = kotlin.math.abs(settings.themeDim - value) < 0.05f
                Text(
                    name,
                    color = if (selected) PinkBtnDark else SettingsText,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) PinkBtn else SettingsPill)
                        .clickable { pushUndo(); settings.updateThemeDim(value) }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
        Text(
            "Wash intensity · ${dimLabel(settings.themeDim)}",
            color = SettingsMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        Spacer(Modifier.height(22.dp))
        EditLabel("Quick options")
        Row(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(SettingsCard)
                .border(1.dp, Color(0x22FF9EC8), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarIcon(
                Icons.Outlined.Image,
                "Wallpaper",
                selected = settings.customWallpaperUri != null || settings.wallpaperPreset >= 0,
                onClick = onWallpaper
            )
            ToolbarIcon(
                Icons.Outlined.TextFields,
                "Icons",
                selected = settings.showIcons
            ) { settings.updateShowIcons(!settings.showIcons) }
            ToolbarIcon(
                Icons.Outlined.Home,
                "Align end",
                selected = settings.alignEnd
            ) { settings.updateAlignEnd(!settings.alignEnd) }
        }
        Text(
            "Wallpaper · ${if (settings.showIcons) "Icons: on" else "Icons: off"} · ${if (settings.alignEnd) "Align end: on" else "Align end: off"}",
            color = SettingsMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 10.dp)
        )

        Spacer(Modifier.height(20.dp))
        val context = LocalContext.current
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Undo last change",
                color = SettingsText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(SettingsPill)
                    .clickable {
                        settings.applyTheme(undoSnapshot.copy(id = "undo_apply"))
                        Toast.makeText(
                            context,
                            com.maylove.launcher.ui.localizedUiText("Undo last change"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
            Text(
                "Reset to default",
                color = SettingsMuted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .clickable {
                        pushUndo()
                        settings.resetThemeToDefault()
                        Toast.makeText(
                            context,
                            com.maylove.launcher.ui.localizedUiText("Theme reset to default"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
        Text(
            "Restore Maylove Pink colors",
            color = SettingsMuted.copy(alpha = 0.7f),
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 6.dp)
        )

        Spacer(Modifier.height(22.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFFFB6D9), Color(0xFFFF9EC8), Color(0xFFE8A0FF))
                    )
                )
                .clickable {
                    themeName = "Tema ${settings.myThemes.size + 1}"
                    showSaveDialog = true
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Save to My Themes", color = PinkBtnDark, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "Current colors stay on Home. Saving keeps a copy in My Themes.",
            color = SettingsMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp)
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = SettingsCard,
            title = { Text("Save theme", color = SettingsText) },
            text = {
                OutlinedTextField(
                    value = themeName,
                    onValueChange = { themeName = it.take(40) },
                    singleLine = true,
                    label = { Text("Theme name") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = themeName.trim().ifBlank { "Tema ${settings.myThemes.size + 1}" }
                    showSaveDialog = false
                    onDone(name)
                }) { Text("Save", color = SettingsAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = SettingsMuted) }
            }
        )
    }
}

@Composable
internal fun EditLabel(text: String) {
    Text(text, color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
internal fun ToolbarIcon(icon: ImageVector, description: String, selected: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                if (selected) PinkBtn.copy(alpha = 0.95f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                1.dp,
                if (selected) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f),
                CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (selected) PinkBtnDark else SettingsText.copy(alpha = 0.9f),
            modifier = Modifier.size(22.dp)
        )
    }
}
