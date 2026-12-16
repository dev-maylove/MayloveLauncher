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

// Dark neon palette + soft pink controls
private val SettingsBg = Color(0xFF0B0614)          // near-black with purple neon base
private val SettingsText = Color(0xFFF3E8FF)        // soft lilac-white
private val SettingsMuted = Color(0xFFA894C4)       // muted neon lavender
private val SettingsAccent = Color(0xFFFF9EC8)      // soft pink accent
private val SettingsPill = Color(0xFF1A1230)        // deep neon purple pill
private val SettingsCard = Color(0xFF140C24)        // dark card
private val SettingsCardSoft = Color(0xFF1C1233)    // slightly lifted card
private val PinkBtn = Color(0xFFFFB6D9)             // soft pink button
private val PinkBtnDark = Color(0xFF2A1030)         // text on pink
private val SwitchTrackOn = Color(0xFFFF9EC8)       // soft pink track ON
private val SwitchTrackOff = Color(0xFF2A2040)      // dark neon track OFF
private val SwitchThumb = Color(0xFFFFE6F2)         // soft pink-white thumb

private enum class SettingsPage {
    Main, Productivity, Themes, ThemesMy, ThemesReady, ThemesCommunity,
    ThemesEdit, ThemesWallpaper, Help, Advanced, HiddenApps, Backup, Guide,
    FlowerPetal, About
}

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hiddenApps: List<AppInfo>,
    onUnhideApp: (String) -> Unit,
    onBack: () -> Unit,
    onOpenWidgets: () -> Unit = {}
) {
    var page by remember { mutableStateOf(SettingsPage.Main) }
    var guideFrom by remember { mutableStateOf(SettingsPage.Help) }
    val context = LocalContext.current

    BackHandler {
        page = when (page) {
            SettingsPage.Main -> { onBack(); return@BackHandler }
            SettingsPage.ThemesWallpaper -> SettingsPage.ThemesEdit
            SettingsPage.ThemesMy, SettingsPage.ThemesReady, SettingsPage.ThemesCommunity,
            SettingsPage.ThemesEdit -> SettingsPage.Themes
            SettingsPage.HiddenApps -> SettingsPage.Productivity
            SettingsPage.FlowerPetal -> SettingsPage.Advanced
            SettingsPage.Guide -> guideFrom
            else -> SettingsPage.Main
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(SettingsBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val goingDeeper = targetState.ordinal > initialState.ordinal
                if (goingDeeper) {
                    (slideInHorizontally { it / 4 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally { -it / 5 } + fadeOut(tween(160)))
                } else {
                    (slideInHorizontally { -it / 4 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally { it / 5 } + fadeOut(tween(160)))
                }
            },
            label = "settings-page"
        ) { current ->
            when (current) {
                SettingsPage.Main -> MainSettingsPage(
                    onBack = onBack,
                    onOpen = { page = it },
                    version = BuildConfig.VERSION_NAME
                )
                SettingsPage.Productivity -> ProductivityPage(
                    settings = settings,
                    hiddenCount = hiddenApps.size,
                    onBack = { page = SettingsPage.Main },
                    onOpenWidgets = onOpenWidgets,
                    onOpenHidden = { page = SettingsPage.HiddenApps }
                )
                SettingsPage.Themes -> ThemesHubPage(
                    onBack = { page = SettingsPage.Main },
                    onOpen = { page = it }
                )
                SettingsPage.ThemesMy -> MyThemesPage(
                    settings = settings,
                    onBack = { page = SettingsPage.Themes },
                    onPickReady = { page = SettingsPage.ThemesReady },
                    onCreate = { page = SettingsPage.ThemesEdit }
                )
                SettingsPage.ThemesReady -> ReadyMadeThemesPage(
                    settings = settings,
                    onBack = { page = SettingsPage.Themes },
                    onApplied = { theme ->
                        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tema \u201c${theme.name}\u201d diterapkan"), Toast.LENGTH_SHORT).show()
                        page = SettingsPage.Themes
                    }
                )
                SettingsPage.ThemesCommunity -> CommunityThemesPage(
                    settings = settings,
                    onBack = { page = SettingsPage.Themes },
                    onOpenGuide = {
                        guideFrom = SettingsPage.ThemesCommunity
                        page = SettingsPage.Guide
                    }
                )
                SettingsPage.ThemesEdit -> EditThemePage(
                    settings = settings,
                    onBack = { page = SettingsPage.Themes },
                    onWallpaper = { page = SettingsPage.ThemesWallpaper },
                    onDone = {
                        val saved = settings.saveCurrentThemeAs("Tema ${settings.myThemes.size + 1}")
                        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tema disimpan sebagai \u201c${saved.name}\u201d"), Toast.LENGTH_SHORT).show()
                        page = SettingsPage.Themes
                    }
                )
                SettingsPage.ThemesWallpaper -> WallpaperPickerPage(
                    settings = settings,
                    onBack = { page = SettingsPage.ThemesEdit }
                )
                SettingsPage.Help -> HelpFeedbackPage(
                    onBack = { page = SettingsPage.Main },
                    onOpenGuide = {
                        guideFrom = SettingsPage.Help
                        page = SettingsPage.Guide
                    }
                )
                SettingsPage.Guide -> GuidePage(onBack = { page = guideFrom })
                SettingsPage.HiddenApps -> HiddenAppsPage(
                    hiddenApps = hiddenApps,
                    onUnhide = onUnhideApp,
                    onBack = { page = SettingsPage.Productivity }
                )
                SettingsPage.Backup -> BackupPage(onBack = { page = SettingsPage.Main })
                SettingsPage.Advanced -> AdvancedPage(
                    settings = settings,
                    onBack = { page = SettingsPage.Main },
                    onOpenHomeSettings = {
                        safeStart(context, Intent(Settings.ACTION_HOME_SETTINGS))
                    },
                    onOpenAppInfo = {
                        safeStart(
                            context,
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                        )
                    },
                    onOpenBackup = { page = SettingsPage.Backup },
                    onOpenFlowerPetal = { page = SettingsPage.FlowerPetal }
                )
                SettingsPage.FlowerPetal -> FlowerPetalSettingsPage(
                    settings = settings,
                    onBack = { page = SettingsPage.Advanced }
                )
                SettingsPage.About -> AboutPage(
                    settings = settings,
                    onBack = { page = SettingsPage.Main }
                )
            }
        }
    }
}

@Composable
private fun MainSettingsPage(
    onBack: () -> Unit,
    onOpen: (SettingsPage) -> Unit,
    version: String
) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
    ) {
        Spacer(Modifier.height(20.dp))

        // Brand header
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(80.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFFFF9EC8), Color(0xFFB388FF), Color(0xFF7C4DFF))
                    )
                )
                .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text("M", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "MaYlove Settings",
            color = SettingsText,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp, bottom = 28.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(SettingsPill)
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            Text("Free version", color = SettingsAccent, fontSize = 12.sp)
        }

        // Primary navigation group
        NavSectionLabel("MAIN")
        NavCard {
            NavItem(
                icon = Icons.Outlined.StarOutline,
                title = "Productivity",
                subtitle = "Stay efficient and organized",
                onClick = { onOpen(SettingsPage.Productivity) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Brush,
                title = "Themes",
                subtitle = "Give your home screen your personal touch",
                onClick = { onOpen(SettingsPage.Themes) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Save,
                title = "Backup & Restore",
                subtitle = "Cadangkan pengaturan, favorit, dan tema",
                accent = true,
                onClick = { onOpen(SettingsPage.Backup) }
            )
        }

        Spacer(Modifier.height(18.dp))
        NavSectionLabel("SUPPORT")
        NavCard {
            NavItem(
                icon = Icons.Outlined.HelpOutline,
                title = "Help & Feedback",
                subtitle = "Guides, bugs, and support",
                onClick = { onOpen(SettingsPage.Help) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Share,
                title = "Share launcher",
                subtitle = "Ajak teman mencoba MaYlove Launcher",
                onClick = { shareApp(context) }
            )
        }

        Spacer(Modifier.height(18.dp))
        NavSectionLabel("SYSTEM")
        NavCard {
            NavItem(
                icon = Icons.Outlined.MoreHoriz,
                title = "Advanced",
                subtitle = "Backup, launcher, privacy",
                onClick = { onOpen(SettingsPage.Advanced) }
            )
            NavDivider()
            NavItem(
                icon = Icons.Outlined.Info,
                title = "About MaYlove",
                subtitle = "Identity, version, and legal information",
                onClick = { onOpen(SettingsPage.About) }
            )
        }

        Text(
            "MaYlove Launcher $version",
            color = SettingsMuted.copy(alpha = 0.55f),
            fontSize = 12.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 36.dp, bottom = 28.dp)
        )
    }
}

@Composable
private fun AboutPage(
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
private fun AboutInfoRow(label: String, value: String) {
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
private fun AboutFeatureRow(name: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp)) {
        Text(name, color = SettingsAccent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text(detail, color = SettingsMuted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun ThemesHubPage(onBack: () -> Unit, onOpen: (SettingsPage) -> Unit) {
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
private fun MyThemesEmpty(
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
private fun MiniPhonePreview(bg: Color, modifier: Modifier) {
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
private fun MyThemesPage(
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
                    Text(t.name, color = SettingsText, fontSize = 16.sp, fontWeight = FontWeight.Medium)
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
private fun ReadyMadeThemesPage(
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
            Text(theme.name, color = SettingsText, fontSize = 18.sp, fontWeight = FontWeight.Medium)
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
private fun ThemePreview(spec: ThemeSpec, modifier: Modifier = Modifier, alignEnd: Boolean = false) {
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
private fun CommunityThemesPage(settings: LauncherSettings, onBack: () -> Unit, onOpenGuide: () -> Unit) {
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
private fun CommunityCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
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
private fun EditThemePage(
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
private fun EditLabel(text: String) {
    Text(text, color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun ToolbarIcon(icon: ImageVector, onClick: () -> Unit) {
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

private data class WallpaperCategory(val name: String, val colors: List<Color>, val style: String)

@Composable
private fun WallpaperPickerPage(settings: LauncherSettings, onBack: () -> Unit) {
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
                settings.updateWallpaperUri(null); settings.updateWallpaperPreset(-1)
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
                    runCatching { context.contentResolver.takePersistableUriPermission(Uri.parse(photoUri), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    settings.updateWallpaperUri(photoUri)
                } else settings.updateWallpaperPreset(index)
                previewIndex = null; previewPhoto = false; pendingUri = null
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Wallpaper diterapkan"), Toast.LENGTH_SHORT).show()
            }) { Text("Terapkan", color = SettingsAccent) } },
            dismissButton = { TextButton(onClick = { previewIndex = null; previewPhoto = false; pendingUri = null }) { Text("Batal", color = SettingsMuted) } }
        )
    }
}

@Composable
private fun WallpaperPhotoPreview(uriText: String) {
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
private fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical=6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 14.sp)
            Text(subtitle, color = SettingsMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---- Productivity ----

@Composable
private fun ProductivityPage(
    settings: LauncherSettings,
    hiddenCount: Int,
    onBack: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenHidden: () -> Unit
) {
    val context = LocalContext.current

    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) settings.updateCalendarPreview(true)
        else Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Izin kalender diperlukan untuk menampilkan agenda"), Toast.LENGTH_SHORT).show()
    }
    val lockAdmin = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (QuickLock.isAdminActive(context)) settings.updateQuickLock(true)
        else Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Izin admin tidak diberikan, Quick Lock tidak aktif"), Toast.LENGTH_SHORT).show()
    }

    // Notification Listener is special access, not a runtime permission. Android may
    // block it as a restricted setting for sideloaded apps. Guide the user through
    // App Info first, then the system Notification Access screen; never bypass either gate.
    fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

    var notificationAccessGranted by remember { mutableStateOf(hasNotificationAccess()) }
    var notificationHelpStep by remember { mutableStateOf(0) } // 0=closed, 1=App Info, 2=Notification Access
    var pendingNotificationFeature by remember { mutableStateOf<String?>(null) }

    fun applyPendingNotificationFeature() {
        when (pendingNotificationFeature) {
            "home" -> settings.updateHomeScreenNotifications(true)
            "media" -> settings.updateMediaPlayer(true)
            "summary" -> settings.updateNotificationSummary(true)
        }
        pendingNotificationFeature = null
    }

    val appInfoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        notificationAccessGranted = hasNotificationAccess()
        if (notificationAccessGranted) {
            applyPendingNotificationFeature()
            notificationHelpStep = 0
        } else {
            // Returning from App Info means the user can now continue to the
            // Notification Access screen (and enable Restricted Settings if shown).
            notificationHelpStep = 2
        }
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        notificationAccessGranted = hasNotificationAccess()
        if (notificationAccessGranted) {
            applyPendingNotificationFeature()
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Notification Access aktif"), Toast.LENGTH_SHORT).show()
        } else {
            pendingNotificationFeature = null
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Notification Access belum diaktifkan"), Toast.LENGTH_LONG).show()
        }
        notificationHelpStep = 0
    }

    fun requestNotificationAccess(feature: String? = null): Boolean {
        notificationAccessGranted = hasNotificationAccess()
        if (notificationAccessGranted) return false
        pendingNotificationFeature = feature
        notificationHelpStep = 1
        return true
    }

    fun openAppInfoForRestrictedSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
        try {
            appInfoLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak dapat membuka Info Aplikasi"), Toast.LENGTH_LONG).show()
        }
    }

    fun openNotificationListenerSettings() {
        try {
            notificationSettingsLauncher.launch(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Pengaturan akses notifikasi tidak tersedia di perangkat ini"), Toast.LENGTH_LONG).show()
        }
    }

    fun needUsageAccess(): Boolean {
        val granted = UsageRepository(context).hasAccess()
        if (!granted) {
            Toast.makeText(
                context,
                com.maylove.launcher.ui.localizedUiText("Aktifkan Usage access untuk MaYlove Launcher, lalu kembali ke sini"),
                Toast.LENGTH_LONG
            ).show()
            safeStart(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        return !granted
    }

    fun openCalendarApp() {
        try {
            context.startActivity(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak ada aplikasi kalender yang tersedia"), Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader("Productivity", onBack)

        SectionHeader("Instant Access")
        NavRow(
            Icons.Outlined.Notifications,
            "Notification Access",
            if (notificationAccessGranted) "Aktif · akses notifikasi sudah diberikan" else "Belum aktif · ketuk untuk melihat panduan izin"
        ) {
            notificationAccessGranted = hasNotificationAccess()
            if (requestNotificationAccess()) Unit
            else openNotificationListenerSettings()
        }
        ToggleRow(
            Icons.Outlined.Notifications, "Home Screen Notifications",
            "Titik penanda di aplikasi yang punya notifikasi (butuh akses notifikasi)",
            checked = settings.homeScreenNotifications
        ) { enabled ->
            if (enabled && requestNotificationAccess("home")) settings.updateHomeScreenNotifications(false)
            else settings.updateHomeScreenNotifications(enabled)
        }
        ToggleRow(
            Icons.Outlined.CalendarToday, "Calendar Preview",
            "Acara kalender berikutnya tampil di bawah jam",
            checked = settings.calendarPreview
        ) { on ->
            if (!on) settings.updateCalendarPreview(false)
            else if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
                settings.updateCalendarPreview(true)
            } else calendarPermission.launch(Manifest.permission.READ_CALENDAR)
        }
        NavRow(Icons.Outlined.CalendarToday, "Open Calendar", "Buka aplikasi kalender di perangkat") { openCalendarApp() }
        NavRow(Icons.Outlined.Cloud, "Weather Forecast", "Buka prakiraan cuaca di peramban") {
            safeStart(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather")))
        }
        ToggleRow(
            Icons.Outlined.PlayArrow, "Media Player",
            "Kartu lagu yang sedang diputar dengan tombol putar/jeda (butuh akses notifikasi)",
            checked = settings.mediaPlayer
        ) { enabled ->
            if (enabled && requestNotificationAccess("media")) settings.updateMediaPlayer(false)
            else settings.updateMediaPlayer(enabled)
        }
        ToggleRow(
            Icons.Outlined.MusicNote, "Music Apps",
            "Pintasan aplikasi musik di Home saat tidak ada lagu diputar",
            checked = settings.musicApps
        ) { settings.updateMusicApps(it) }

        SectionHeader("Digital Wellbeing")
        ToggleRow(
            Icons.Outlined.Timer, "Usage Breaker",
            "Pengingat istirahat setelah 2 jam memakai aplikasi dalam sehari (butuh Usage access)",
            checked = settings.usageBreaker
        ) { enabled ->
            if (enabled) {
                // Jangan tampilkan fitur sebagai aktif jika akses khusus belum diberikan.
                settings.updateUsageBreaker(!needUsageAccess())
            } else settings.updateUsageBreaker(false)
        }
        ToggleRow(
            Icons.Outlined.Notifications, "Notification Summary",
            "Ringkasan jumlah notifikasi di Home; ketuk untuk membuka aplikasi teratas",
            checked = settings.notificationSummary
        ) { enabled ->
            if (enabled && requestNotificationAccess("summary")) settings.updateNotificationSummary(false)
            else settings.updateNotificationSummary(enabled)
        }

        SectionHeader("App Organization")
        NavRow(
            Icons.Outlined.VisibilityOff, "Hide Apps",
            if (hiddenCount == 0) "Sembunyikan aplikasi dari Home dan All Apps" else "$hiddenCount aplikasi disembunyikan",
            onOpenHidden
        )
        NavRow(Icons.Outlined.Folder, "App Notification Settings", "Atur notifikasi per aplikasi di Android") {
            safeStart(context, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
        }
        ToggleRow(
            Icons.Outlined.StarOutline, "Suggest Often-Used Apps",
            "Tampilkan 3 aplikasi yang paling sering dipakai di Home (butuh Usage access)",
            checked = settings.suggestOftenUsed
        ) { enabled ->
            if (enabled) {
                settings.updateSuggestOftenUsed(!needUsageAccess())
            } else settings.updateSuggestOftenUsed(false)
        }
        ToggleRow(
            Icons.Outlined.Timer, "Sort App List by Usage",
            "Di tiap huruf, aplikasi yang paling sering dipakai tampil lebih dulu (butuh Usage access)",
            checked = settings.sortByUsage
        ) { enabled ->
            if (enabled) {
                settings.updateSortByUsage(!needUsageAccess())
            } else settings.updateSortByUsage(false)
        }

        SectionHeader("Smart Search")
        ToggleRow(
            Icons.Outlined.Search, "Smart Search",
            "Tampilkan \u201cCari di web\u201d di hasil pencarian aplikasi",
            checked = settings.smartSearch
        ) { settings.updateSmartSearch(it) }

        SectionHeader("Shortcuts & Gestures")
        ToggleRow(
            Icons.Outlined.Apps, "MaYlove Button",
            "Tombol mengambang di Home untuk membuka semua aplikasi",
            checked = settings.mayloveButton
        ) { settings.updateMayloveButton(it) }
        ToggleRow(
            Icons.Outlined.Lock, "Quick Lock",
            "Ketuk dua kali di Home untuk mengunci layar (butuh izin admin perangkat)",
            checked = settings.quickLock
        ) { on ->
            if (!on) {
                settings.updateQuickLock(false)
                QuickLock.removeAdmin(context)
            } else if (QuickLock.isAdminActive(context)) {
                settings.updateQuickLock(true)
            } else {
                lockAdmin.launch(QuickLock.requestAdminIntent(context))
            }
        }

        SectionHeader("Advanced")
        NavRow(Icons.Outlined.Widgets, "Manage Widgets", "Add, preview, and remove Android widgets", onOpenWidgets)
        ToggleRow(
            Icons.Outlined.BatteryStd, "Show Battery Percentage",
            "Tampilkan persentase baterai di samping tanggal",
            checked = settings.showBatteryPercent
        ) { settings.updateShowBatteryPercent(it) }
        ToggleRow(
            Icons.Outlined.ScreenRotation, "Allow Home Screen Rotation",
            "Jika mati, Home terkunci dalam mode potret",
            checked = settings.allowHomeRotation
        ) { settings.updateAllowHomeRotation(it) }
        ToggleRow(
            Icons.Outlined.Vibration, "Allow Haptic Feedback",
            "Getaran halus saat memilih huruf dan membuka aplikasi",
            checked = settings.allowHaptic
        ) { settings.updateAllowHaptic(it) }
        Spacer(Modifier.height(32.dp))
    }

    if (notificationHelpStep == 1) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                notificationHelpStep = 0
                pendingNotificationFeature = null
            },
            containerColor = SettingsCard,
            title = { Text("Langkah 1 dari 2 · Info Aplikasi", color = SettingsText) },
            text = {
                Text(
                    "Android dapat membatasi Notification Access untuk aplikasi yang dipasang dari luar toko aplikasi. " +
                        "Buka Info Aplikasi MaYlove Launcher. Jika menu ⋮ menampilkan Allow restricted settings, pilih menu tersebut. " +
                        "Setelah kembali ke launcher, lanjutkan ke langkah kedua. Perlindungan Android ini tidak dapat dilewati oleh aplikasi.",
                    color = SettingsMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    openAppInfoForRestrictedSettings()
                }) { Text("Buka Info Aplikasi", color = SettingsAccent) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    pendingNotificationFeature = null
                }) { Text("Nanti", color = SettingsMuted) }
            }
        )
    }

    if (notificationHelpStep == 2) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = {
                notificationHelpStep = 0
                pendingNotificationFeature = null
            },
            containerColor = SettingsCard,
            title = { Text("Langkah 2 dari 2 · Akses Notifikasi", color = SettingsText) },
            text = {
                Text(
                    "Sekarang buka Notification Access, lalu aktifkan MaYlove Launcher dan setujui konfirmasi Android. " +
                        "Fitur yang tadi dipilih akan diaktifkan otomatis setelah akses terdeteksi. Jika belum aktif, periksa kembali pengaturan ini.",
                    color = SettingsMuted,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    openNotificationListenerSettings()
                }) { Text("Buka Akses Notifikasi", color = SettingsAccent) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = {
                    notificationHelpStep = 0
                    pendingNotificationFeature = null
                }) { Text("Nanti", color = SettingsMuted) }
            }
        )
    }

}

@Composable
private fun HelpFeedbackPage(onBack: () -> Unit, onOpenGuide: () -> Unit) {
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
            onOpenGuide
        )

        MenuRow(
            Icons.Outlined.Share,
            "Share MaYlove Launcher",
            "Ajak teman mencoba launcher ini"
        ) { shareApp(context) }

        MenuRow(
            Icons.Outlined.Lightbulb,
            "Request a feature",
            "Do you have an idea for MaYlove Launcher?"
        ) {
            openEmail(context, "Feature request \u2014 MaYlove Launcher", "Describe your idea:\n\n")
        }

        MenuRow(
            Icons.Outlined.BugReport,
            "Report a bug",
            "Is something not working as it should?"
        ) {
            openEmail(
                context,
                "Bug report \u2014 MaYlove Launcher ${BuildConfig.VERSION_NAME}",
                "What happened?\n\nSteps to reproduce:\n1.\n2.\n\nDevice / Android version:\n"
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
            Icons.Outlined.HelpOutline,
            "Help Page",
            "Panduan fitur, izin yang diminta, dan pemecahan masalah",
            onOpenGuide
        )

        MenuRow(
            Icons.Outlined.Email,
            "Contact our support",
            "Get in touch when facing individual or complex issues"
        ) {
            openEmail(context, "Support \u2014 MaYlove Launcher", "")
        }

        Spacer(Modifier.height(32.dp))
    }
}

private fun shareApp(context: android.content.Context) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "Coba MaYlove Launcher: launcher Android minimalis dengan Flower App Drawer, favorit, dan tema."
        )
    }
    try {
        context.startActivity(Intent.createChooser(send, "Bagikan MaYlove Launcher").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak ada aplikasi untuk membagikan"), Toast.LENGTH_SHORT).show()
    }
}

private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

private class GuideSection(val title: String, val body: String)

private val GuideSections = listOf(
    GuideSection(
        "Home dan favorit",
        "Home menampilkan jam, tanggal, dan daftar favorit. Tahan sebuah aplikasi lalu pilih \u201cTambah ke favorit\u201d. " +
            "Favorit bisa dipindah naik/turun dari menu yang sama. Ketuk dua kali di area kosong untuk membuka semua aplikasi."
    ),
    GuideSection(
        "Pencarian",
        "Tombol Cari di kanan atas Home membuka All Apps dengan keyboard. Hasil diurutkan: yang diawali kata kunci lebih dulu. " +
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
private fun GuidePage(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("Help Page", onBack)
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
private fun HiddenAppsPage(hiddenApps: List<AppInfo>, onUnhide: (String) -> Unit, onBack: () -> Unit) {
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
                MenuRow(Icons.Outlined.VisibilityOff, app.label, "Ketuk untuk menampilkan kembali") {
                    onUnhide(app.packageName)
                }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun BackupPage(onBack: () -> Unit) {
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = try {
                context.contentResolver.openOutputStream(uri)?.use {
                    it.write(BackupManager.export(context).toByteArray(Charsets.UTF_8))
                } != null
            } catch (_: Exception) {
                false
            }
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText(if (ok) "Cadangan disimpan" else "Gagal menyimpan cadangan"), Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.use { BackupManager.readBackupText(it) }
            } catch (_: Exception) {
                null
            }
            if (text != null && BackupManager.import(context, text)) {
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Cadangan dipulihkan"), Toast.LENGTH_SHORT).show()
                // Muat ulang agar semua state membaca data yang baru dipulihkan.
                context.findActivity()?.recreate()
            } else {
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Berkas cadangan tidak valid"), Toast.LENGTH_LONG).show()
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
            "Cadangan berisi pengaturan, favorit, aplikasi tersembunyi, dan tema. Widget tidak ikut karena hanya berlaku di perangkat ini. " +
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
private fun InfoDialog(title: String, text: String, onDismiss: () -> Unit) {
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

private fun openEmail(context: android.content.Context, subject: String, body: String) {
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

@Composable
private fun AdvancedPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenFlowerPetal: () -> Unit = {}
) {
    val context = LocalContext.current
    var dialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("Advanced", onBack)

        SectionHeader("Language")
        MenuRow(
            Icons.Outlined.Description,
            "App Language",
            if (settings.appLanguage == "id") "Bahasa Indonesia" else "English"
        ) {
            settings.updateAppLanguage(if (settings.appLanguage == "id") "en" else "id")
        }

        SectionHeader("Notification Privacy")
        ToggleRow(
            Icons.Outlined.Notifications,
            "Show notification previews",
            if (settings.notificationPreview) "Tampilkan judul dan isi notifikasi di Home" else "Mode privat: hanya jumlah notifikasi yang ditampilkan",
            checked = settings.notificationPreview,
            onChange = { settings.updateNotificationPreview(it); LauncherNotificationListener.refreshFromHome() }
        )

        SectionHeader("Tampilan")
        ToggleRow(
            Icons.Outlined.Apps,
            "Ikon aplikasi",
            "Tampilkan ikon di daftar semua aplikasi",
            checked = settings.showIcons,
            onChange = { settings.updateShowIcons(it) }
        )
        ToggleRow(
            Icons.Outlined.Home,
            "Rata kanan di Home",
            "Jam, tanggal, dan favorit rata ke kanan",
            checked = settings.alignEnd,
            onChange = { settings.updateAlignEnd(it) }
        )
        TextSizeRow(settings)

        MenuRow(
            Icons.Outlined.Brush,
            "Animasi kelopak bunga",
            "Gaya mekar, kecepatan, stagger, ripple"
        ) { onOpenFlowerPetal() }

        MenuRow(
            Icons.Outlined.Info,
            "App Info",
            "Version ${BuildConfig.VERSION_NAME}"
        ) { onOpenAppInfo() }

        MenuRow(
            Icons.Outlined.Save,
            "Backup & Restore",
            null
        ) {
            onOpenBackup()
        }

        MenuRow(
            Icons.Outlined.Description,
            "Changelog",
            null
        ) {
            Toast.makeText(
                context,
                com.maylove.launcher.ui.localizedUiText("""MaYlove Launcher ${BuildConfig.VERSION_NAME}
• Themes & Productivity menus
• Flower App Drawer & animations
• Settings redesign"""),
                Toast.LENGTH_LONG
            ).show()
        }

        MenuRow(
            Icons.Outlined.Home,
            "Change Default Launcher",
            null
        ) { onOpenHomeSettings() }

        MenuRow(
            Icons.Outlined.Delete,
            "Uninstall launcher",
            null
        ) {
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

        MenuRow(
            Icons.Outlined.Refresh,
            "Restart MaYlove Launcher",
            "Have you tried turning it off and on again?"
        ) {
            // Soft restart: relaunch main activity and finish current task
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

        Spacer(Modifier.height(28.dp))

        TextLink("Privacy Policy") { dialog = (if (settings.appLanguage == "id") "Kebijakan Privasi" else "Privacy Policy") to LegalDocuments.privacy(settings.appLanguage) }
        TextLink("Terms & Conditions") { dialog = (if (settings.appLanguage == "id") "Syarat & Ketentuan" else "Terms & Conditions") to LegalDocuments.terms(settings.appLanguage) }
        TextLink("Privacy Settings") {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_PRIVACY_SETTINGS)
                )
            } catch (_: Exception) {
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Privacy settings unavailable"), Toast.LENGTH_SHORT).show()
            }
        }
        TextLink("Open source licenses") { dialog = (if (settings.appLanguage == "id") "Lisensi Open Source" else "Open Source Licenses & Notices") to LegalDocuments.licenses(settings.appLanguage) }

        dialog?.let { (title, body) -> InfoDialog(title, body) { dialog = null } }

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun TextLink(label: String, onClick: () -> Unit) {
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
private fun RoundBack(onBack: () -> Unit, modifier: Modifier = Modifier) {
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
private fun SubPageHeader(title: String, onBack: () -> Unit) {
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
private fun SectionHeader(text: String) {
    Text(
        text,
        color = SettingsAccent,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp, start = 4.dp)
    )
}


@Composable
private fun NavSectionLabel(text: String) {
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
private fun NavCard(content: @Composable () -> Unit) {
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
private fun NavDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 62.dp, end = 16.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.06f))
    )
}

@Composable
private fun NavItem(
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
private fun MenuRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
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
            Text(title, color = SettingsText, fontSize = 17.sp)
            if (subtitle != null) {
                Text(subtitle, color = SettingsMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
    }
}

@Composable
private fun ToggleRow(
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
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (enabled) SettingsText else SettingsMuted, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = if (enabled) SettingsText else SettingsMuted, fontSize = 15.sp)
            if (subtitle != null) {
                Text(subtitle, color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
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
private fun NavRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    // Productivity actions are rendered as clearly visible, full-width buttons.
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SettingsCardSoft)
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
            Icon(icon, null, tint = SettingsAccent, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Text(subtitle, color = SettingsMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
            }
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SettingsMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun safeStart(context: android.content.Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Cannot open settings"), Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun TextSizeRow(settings: LauncherSettings) {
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
private fun FlowerPetalSettingsPage(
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
