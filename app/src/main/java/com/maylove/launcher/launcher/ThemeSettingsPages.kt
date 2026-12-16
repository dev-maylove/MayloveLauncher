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
import com.maylove.launcher.settings.AccentChoices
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
import androidx.compose.material.icons.outlined.AddCircleOutline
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
import androidx.compose.material.icons.outlined.HelpOutline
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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

@Composable
internal fun AboutPage(
    settings: LauncherSettings,
    onBack: () -> Unit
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
            .padding(horizontal = 28.dp)
    ) {
        Spacer(Modifier.height(36.dp))
        Text(
            "Themes",
            color = SettingsText,
            fontSize = 28.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 36.dp)
        )
        MenuRow(Icons.Outlined.AddCircleOutline, "Create Theme", "Build a new theme from scratch") {
            onOpen(SettingsPage.ThemesEdit)
        }
        MenuRow(Icons.Outlined.Edit, "Edit Current Theme", "Fine-tune your setup") {
            onOpen(SettingsPage.ThemesEdit)
        }
        MenuRow(Icons.Outlined.Folder, "My Themes", "Your custom creations and imported themes") {
            onOpen(SettingsPage.ThemesMy)
        }
        MenuRow(Icons.Outlined.Brush, "Ready-Made Themes", "Pick from handcrafted themes with just one tap") {
            onOpen(SettingsPage.ThemesReady)
        }
        MenuRow(Icons.Outlined.FavoriteBorder, "Share & Import Themes", "Bagikan temamu atau impor tema dari teman") {
            onOpen(SettingsPage.ThemesCommunity)
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "Back",
            color = SettingsMuted,
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(onClick = onBack)
                .padding(16.dp)
        )
    }
}

// ---- My Themes empty state ----

@Composable
internal fun MyThemesEmpty(
    onBack: () -> Unit,
    onPickReady: () -> Unit,
    onCreate: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        RoundBack(onBack, Modifier.padding(start = 20.dp, top = 12.dp))

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Decorative phone previews
            Row(
                horizontalArrangement = Arrangement.spacedBy((-28).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniPhonePreview(Color(0xFFE07A4A), Modifier.width(88.dp).height(160.dp))
                MiniPhonePreview(Color(0xFF6BA3D4), Modifier.width(100.dp).height(180.dp))
                MiniPhonePreview(Color(0xFF5BB8A0), Modifier.width(88.dp).height(160.dp))
            }
            Spacer(Modifier.height(36.dp))
            Text("Nothing Here Yet", color = SettingsText, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Text(
                "Pick from ready-made themes with just one tap or\ncreate your own from scratch",
                color = SettingsMuted,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp, bottom = 36.dp)
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(PinkBtn)
                    .clickable(onClick = onPickReady)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Brush, null, tint = PinkBtnDark, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Pick Ready-Made Theme", color = PinkBtnDark, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
            Text(
                "Create Own Theme",
                color = SettingsText,
                fontSize = 15.sp,
                modifier = Modifier
                    .padding(top = 18.dp)
                    .clickable(onClick = onCreate)
                    .padding(12.dp)
            )
        }
    }
}

@Composable
internal fun MiniPhonePreview(bg: Color, modifier: Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(2.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
    ) {
        Column(Modifier.padding(10.dp)) {
            Text("12:00", color = Color.White.copy(0.9f), fontSize = 14.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(8.dp))
            repeat(3) {
                Box(
                    Modifier
                        .padding(vertical = 3.dp)
                        .fillMaxWidth(0.7f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White.copy(0.35f))
                )
            }
        }
    }
}


@Composable
internal fun MyThemesPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onPickReady: () -> Unit,
    onCreate: () -> Unit
) {
    val context = LocalContext.current
    if (settings.myThemes.isEmpty()) {
        MyThemesEmpty(onBack, onPickReady, onCreate)
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader("My Themes", onBack)
        settings.myThemes.forEach { t ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SettingsCardSoft)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(Color(t.top), Color(t.bottom)))),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(t.accent))
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(translate = false, text = t.name, color = SettingsText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text("Aksen dan latar tersimpan", color = SettingsMuted, fontSize = 12.sp)
                }
                Text(
                    "Terapkan",
                    color = SettingsAccent,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable {
                            settings.applyTheme(t)
                            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tema \u201c${t.name}\u201d diterapkan"), Toast.LENGTH_SHORT).show()
                        }
                        .padding(8.dp)
                )
                Text(
                    "Hapus",
                    color = SettingsMuted,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable { settings.deleteTheme(t.id) }
                        .padding(8.dp)
                )
            }
        }
        Text(
            "Buat tema baru",
            color = SettingsText,
            fontSize = 15.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .clickable(onClick = onCreate)
                .padding(16.dp)
        )
        Spacer(Modifier.height(24.dp))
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

    Box(Modifier.fillMaxSize()) {
        RoundBack(onBack, Modifier.padding(start = 20.dp, top = 12.dp))

        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThemePreview(
                spec = theme,
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .aspectRatio(0.52f),
                alignEnd = settings.alignEnd
            )
            Spacer(Modifier.height(14.dp))
            Text(translate = false, text = theme.name, color = SettingsText, fontSize = 18.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ReadyThemes.forEachIndexed { i, t ->
                    Box(
                        Modifier
                            .size(if (i == selected) 36.dp else 28.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(t.top), Color(t.bottom))))
                            .border(if (i == selected) 2.dp else 0.dp, Color.White, CircleShape)
                            .clickable { selected = i }
                    )
                }
            }

            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .padding(horizontal = 40.dp, vertical = 28.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFFD1C4E9))
                    .clickable {
                        settings.applyTheme(theme)
                        onApplied(theme)
                    }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Check, null, tint = Color(0xFF311B92), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Apply theme", color = Color(0xFF311B92), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/** Pratinjau Home dengan nilai tema sungguhan (aksen, gradien, redup). */
@Composable
internal fun ThemePreview(spec: ThemeSpec, modifier: Modifier = Modifier, alignEnd: Boolean = false) {
    val shape = RoundedCornerShape(24.dp)
    val accent = Color(spec.accent)
    Box(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF3B3B4F), Color(0xFF1B1B26))))
            .border(2.dp, Color.White.copy(alpha = 0.2f), shape)
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(spec.top).copy(alpha = spec.dim),
                            Color(spec.bottom).copy(alpha = spec.dim)
                        )
                    )
                )
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 26.dp, end = 14.dp, top = 16.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
        ) {
            Text("9:41", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
            Text("Fri, Dec 4", color = Color.White.copy(0.7f), fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            listOf("WhatsApp", "Chrome", "Kamera", "Musik").forEach {
                Text(it, color = Color.White.copy(0.9f), fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp))
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            "ABCDE".forEach { c ->
                Text(
                    c.toString(),
                    color = if (c == 'C') accent else Color.White.copy(0.6f),
                    fontSize = if (c == 'C') 12.sp else 8.sp,
                    fontWeight = if (c == 'C') FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

// ---- Community themes sheet ----

@Composable
internal fun CommunityThemesPage(settings: LauncherSettings, onBack: () -> Unit, onOpenGuide: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(SettingsBg)
    ) {
        SubPageHeader("Themes", onBack)
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(SettingsCard)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("Share & Import", color = SettingsText, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Text(
                "Bagikan temamu sebagai teks ke aplikasi apa pun, atau tempel tema dari temanmu ke My Themes.",
                color = SettingsMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            CommunityCard(Icons.Outlined.Share, "Share Current Theme", "Kirim tema aktif lewat aplikasi pesan atau email") {
                val text = settings.currentTheme("Tema ${settings.myThemes.size + 1}").toShareText()
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                try {
                    context.startActivity(Intent.createChooser(send, "Bagikan tema"))
                } catch (_: Exception) {
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak ada aplikasi untuk membagikan"), Toast.LENGTH_SHORT).show()
                }
            }
            CommunityCard(Icons.Outlined.Save, "Copy Current Theme", "Salin tema aktif ke clipboard") {
                val text = settings.currentTheme("Tema ${settings.myThemes.size + 1}").toShareText()
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("MaYlove theme", text))
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tema disalin ke clipboard"), Toast.LENGTH_SHORT).show()
            }
            CommunityCard(Icons.Outlined.Download, "Import Theme", "Tambahkan tema yang disalin ke clipboard ke My Themes") {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val clip = clipboard?.primaryClip
                val text = if (clip != null && clip.itemCount > 0) clip.getItemAt(0).coerceToText(context)?.toString() else null
                val spec = parseShareText(text)
                if (spec != null) {
                    settings.addTheme(spec)
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tema \u201c${spec.name}\u201d ditambahkan ke My Themes"), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(
                        context,
                        com.maylove.launcher.ui.localizedUiText("Clipboard tidak berisi tema MaYlove. Salin teks tema yang dibagikan, lalu coba lagi."),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            CommunityCard(Icons.Outlined.HelpOutline, "Need Help?", "Panduan menggunakan MaYlove Launcher", onOpenGuide)
        }
    }
}

@Composable
internal fun CommunityCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(SettingsCardSoft)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(PinkBtn.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = PinkBtnDark, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SettingsMuted)
    }
}

// ---- Edit current theme (preview phone + toolbar) ----

@Composable
internal fun EditThemePage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onWallpaper: () -> Unit,
    onDone: () -> Unit
) {
    val spec = settings.currentTheme()
    val backgrounds = listOf(DEFAULT_TOP to DEFAULT_BOTTOM) + ReadyThemes.drop(1).map { it.top to it.bottom }
    Box(Modifier.fillMaxSize()) {
        RoundBack(onBack, Modifier.padding(start = 16.dp, top = 12.dp))
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = 16.dp, top = 12.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(PinkBtn)
                .clickable(onClick = onDone)
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Outlined.Check, "Simpan tema", tint = PinkBtnDark, modifier = Modifier.size(22.dp))
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 64.dp, bottom = 24.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThemePreview(
                spec = spec,
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .aspectRatio(0.55f),
                alignEnd = settings.alignEnd
            )

            Spacer(Modifier.height(18.dp))
            EditLabel("Warna aksen")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentChoices.forEach { c ->
                    val selected = settings.themeAccent == c
                    Box(
                        Modifier
                            .size(if (selected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(if (selected) 2.dp else 0.dp, Color.White, CircleShape)
                            .clickable { settings.updateThemeAccent(c) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            EditLabel("Latar")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                backgrounds.forEach { (top, bottom) ->
                    val selected = settings.themeTop == top && settings.themeBottom == bottom
                    Box(
                        Modifier
                            .size(if (selected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(top), Color(bottom))))
                            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else Color.White.copy(0.25f), CircleShape)
                            .clickable {
                                settings.updateThemeBackground(top, bottom)
                                // Latar berwarna butuh redup yang cukup agar warnanya terlihat.
                                if (top != DEFAULT_TOP && settings.themeDim < 0.4f) settings.updateThemeDim(0.5f)
                            }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            EditLabel("Redup latar")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("Terang" to DEFAULT_DIM, "Sedang" to 0.4f, "Gelap" to 0.65f).forEach { (name, value) ->
                    val selected = kotlin.math.abs(settings.themeDim - value) < 0.05f
                    Text(
                        name,
                        color = if (selected) PinkBtnDark else SettingsText,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) PinkBtn else SettingsPill)
                            .clickable { settings.updateThemeDim(value) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(PinkBtn)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolbarIcon(Icons.Outlined.Image, onWallpaper)
                ToolbarIcon(Icons.Outlined.TextFields) { settings.updateShowIcons(!settings.showIcons) }
                ToolbarIcon(Icons.Outlined.Home) { settings.updateAlignEnd(!settings.alignEnd) }
            }
            Text(
                "Wallpaper  \u00B7  Ikon aplikasi  \u00B7  Rata kanan",
                color = SettingsMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
internal fun EditLabel(text: String) {
    Text(text, color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
internal fun ToolbarIcon(icon: ImageVector, onClick: () -> Unit) {
    Icon(
        icon,
        contentDescription = null,
        tint = PinkBtnDark,
        modifier = Modifier
            .size(24.dp)
            .clickable(onClick = onClick)
    )
}

// ---- Choose Wallpaper ----

internal data class WallpaperCategory(val name: String, val colors: List<Color>, val style: String)

@Composable
internal fun WallpaperPickerPage(settings: LauncherSettings, onBack: () -> Unit) {
    val context = LocalContext.current
    var pendingUri by remember { mutableStateOf<String?>(null) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var previewPhoto by remember { mutableStateOf(false) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { pendingUri = uri.toString(); previewPhoto = true }
    }
    val categories = remember {
        listOf(
            WallpaperCategory("Aurora", listOf(Color(0xFF120C2C), Color(0xFF542C91)), "Aurora · Premium"),
            WallpaperCategory("Ocean", listOf(Color(0xFF071B32), Color(0xFF00A6A6)), "Ocean · Premium"),
            WallpaperCategory("Rose", listOf(Color(0xFF2B0A1E), Color(0xFFE45B91)), "Rose · Premium"),
            WallpaperCategory("Graphite", listOf(Color(0xFF101820), Color(0xFF536878)), "Graphite · Minimal"),
            WallpaperCategory("Amber", listOf(Color(0xFF25120B), Color(0xFFC17A3A)), "Amber · Warm"),
            WallpaperCategory("Blue Hour", listOf(Color(0xFF07152C), Color(0xFF4169E1)), "Blue Hour · Night"),
            WallpaperCategory("Forest", listOf(Color(0xFF0A251C), Color(0xFF62A878)), "Forest · Nature"),
            WallpaperCategory("Lavender", listOf(Color(0xFF1B1238), Color(0xFFB18CFF)), "Lavender · Dream"),
            WallpaperCategory("Desert", listOf(Color(0xFF29130B), Color(0xFFEA9B54)), "Desert · Warm"),
            WallpaperCategory("Midnight", listOf(Color(0xFF080D20), Color(0xFF263D7A)), "Midnight · Dark"),
            WallpaperCategory("Candy", listOf(Color(0xFF320D35), Color(0xFFFF77B7)), "Candy · Pastel"),
            WallpaperCategory("Glacier", listOf(Color(0xFF061C29), Color(0xFF4DD0E1)), "Glacier · Cool"),
            WallpaperCategory("Monochrome", listOf(Color(0xFF171717), Color(0xFF777777)), "Monochrome · Minimal"),
            WallpaperCategory("Gold", listOf(Color(0xFF281C0A), Color(0xFFD5B76A)), "Gold · Luxury"),
            WallpaperCategory("Indigo", listOf(Color(0xFF0D1830), Color(0xFF6574CD)), "Indigo · Modern"),
            WallpaperCategory("Velvet", listOf(Color(0xFF1A0C26), Color(0xFF734B6D)), "Velvet · Premium")
        )
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(24.dp))
        Text("Wallpaper Studio", color = SettingsAccent, fontSize = 26.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp))
        Text("Pilih gaya, lihat preview, lalu terapkan. Semua pilihan tersimpan di perangkat.",
            color = SettingsMuted, fontSize = 12.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(SettingsCard)
            .clickable {
                val liveIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(context, MayLoveLiveWallpaperService::class.java))
                }
                runCatching { context.startActivity(liveIntent) }.onFailure {
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Preview live wallpaper tidak tersedia di perangkat ini"), Toast.LENGTH_SHORT).show()
                }
            }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PlayArrow, null, tint = SettingsAccent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Live wallpaper Android", color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Aurora bergerak · buka preview sistem Android", color = SettingsMuted, fontSize = 11.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SettingsMuted)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(SettingsCard)
            .clickable { photoPicker.launch(arrayOf("image/*")) }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Image, null, tint = SettingsAccent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Pilih foto dari galeri", color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("Gunakan gambar pribadi", color = SettingsMuted, fontSize = 11.sp)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SettingsMuted)
        }
        Spacer(Modifier.height(18.dp))
        Text("Koleksi MaYLove Premium", color = SettingsText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text("16 gaya visual · gradient artistik · animasi opsional", color = SettingsMuted, fontSize = 11.sp)
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(2), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), userScrollEnabled = false,
            modifier = Modifier.height(1180.dp)) {
            items(categories.size) { index ->
                val cat = categories[index]
                Column(Modifier.clip(RoundedCornerShape(18.dp)).background(SettingsCard)
                    .clickable { previewIndex = index; previewPhoto = false }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1.28f).background(Brush.verticalGradient(cat.colors))) {
                        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha=.20f), Color.Transparent))))
                        Text("PREVIEW", color = Color.White.copy(alpha=.75f), fontSize = 9.sp,
                            modifier = Modifier.align(Alignment.TopEnd).padding(9.dp))
                    }
                    Text(cat.name, color = SettingsText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start=11.dp, top=8.dp))
                    Text(cat.style, color = SettingsMuted, fontSize = 10.sp,
                        modifier = Modifier.padding(start=11.dp, bottom=10.dp))
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Personalisasi wallpaper", color = SettingsText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text("Blur  ${settings.wallpaperBlur.toInt()} dp", color = SettingsMuted, fontSize = 12.sp)
        Slider(value = settings.wallpaperBlur, onValueChange = settings::updateWallpaperBlur, valueRange = 0f..24f)
        Text("Kecerahan  ${(settings.wallpaperBrightness * 100).toInt()}%", color = SettingsMuted, fontSize = 12.sp)
        Slider(value = settings.wallpaperBrightness, onValueChange = settings::updateWallpaperBrightness, valueRange = .35f..1.5f)
        Text("Transparansi ikon  ${(settings.iconOpacity * 100).toInt()}%", color = SettingsMuted, fontSize = 12.sp)
        Slider(value = settings.iconOpacity, onValueChange = settings::updateIconOpacity, valueRange = .25f..1f)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            SettingsSwitchRow("Ikon tema", "Warnai ikon aplikasi yang mendukung monochrome dengan warna tema", settings.themedIcons, settings::updateThemedIcons)
        }
        SettingsSwitchRow("Animasi wallpaper", "Gerakan cahaya lembut di latar launcher", settings.wallpaperMotion, settings::updateWallpaperMotion)
        SettingsSwitchRow("Parallax sensor", "Latar mengikuti kemiringan perangkat", settings.wallpaperParallax, settings::updateWallpaperParallax)
        if (settings.customWallpaperUri != null || settings.wallpaperPreset >= 0) {
            Text("Kembalikan wallpaper bawaan", color = SettingsAccent, modifier = Modifier.clickable {
                val previousUri = settings.customWallpaperUri
                settings.updateWallpaperUri(null)
                settings.updateWallpaperPreset(-1)
                WallpaperImageStore.releasePersistableGrant(context, previousUri)
                WallpaperImageStore.deletePrivateCopy(context, previousUri)
            }.padding(vertical=14.dp))
        }
        Spacer(Modifier.height(24.dp))
    }

    if (previewIndex != null || previewPhoto) {
        val index = previewIndex ?: 0
        val cat = categories[index]
        AlertDialog(
            onDismissRequest = { previewIndex = null; previewPhoto = false; pendingUri = null },
            containerColor = SettingsCard,
            title = { Text(if (previewPhoto) "Preview foto pribadi" else "Preview ${cat.name}", color = SettingsText) },
            text = {
                val photoUri = pendingUri
                if (previewPhoto && photoUri != null) {
                    WallpaperPhotoPreview(photoUri)
                } else {
                    Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(18.dp)).background(Brush.verticalGradient(cat.colors))) {
                        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.White.copy(alpha=.22f), Color.Transparent))))
                        Text("MaYLove Launcher", color = Color.White, fontSize = 18.sp, modifier = Modifier.align(Alignment.BottomStart).padding(18.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                val photoUri = pendingUri
                if (previewPhoto && photoUri != null) {
                    val durableUri = WallpaperImageStore.persist(context, Uri.parse(photoUri))
                    if (durableUri == null) {
                        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Foto tidak dapat disimpan. Coba pilih gambar lain."), Toast.LENGTH_LONG).show()
                        return@TextButton
                    }
                    val previousUri = settings.customWallpaperUri
                    settings.updateWallpaperUri(durableUri.toString())
                    if (previousUri != durableUri.toString()) {
                        WallpaperImageStore.releasePersistableGrant(context, previousUri)
                        WallpaperImageStore.deletePrivateCopy(context, previousUri)
                    }
                } else {
                    val previousUri = settings.customWallpaperUri
                    settings.updateWallpaperPreset(index)
                    WallpaperImageStore.releasePersistableGrant(context, previousUri)
                    WallpaperImageStore.deletePrivateCopy(context, previousUri)
                }
                previewIndex = null; previewPhoto = false; pendingUri = null
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Wallpaper diterapkan"), Toast.LENGTH_SHORT).show()
            }) { Text("Terapkan", color = SettingsAccent) } },
            dismissButton = { TextButton(onClick = { previewIndex = null; previewPhoto = false; pendingUri = null }) { Text("Batal", color = SettingsMuted) } }
        )
    }
}

@Composable
internal fun WallpaperPhotoPreview(uriText: String) {
    val context = LocalContext.current
    val bitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(null, uriText) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 900 || bounds.outHeight / sample > 1200) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(Uri.parse(uriText))?.use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull()
        }
    }
    val loaded = bitmap
    if (loaded != null) androidx.compose.foundation.Image(loaded.asImageBitmap(), null,
        Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(18.dp)), contentScale = ContentScale.Crop)
    else Box(Modifier.fillMaxWidth().height(300.dp).background(SettingsCardSoft), contentAlignment = Alignment.Center) {
        Text("Memuat foto…", color = SettingsMuted)
    }
}

@Composable
internal fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 14.sp)
            Text(subtitle, color = SettingsMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---- Productivity ----
