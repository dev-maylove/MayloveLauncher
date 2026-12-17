package com.maylove.launcher.launcher

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.MutableState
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
import androidx.compose.material3.OutlinedTextField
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
internal val SettingsBg = Color(0xFF0B0614)          // near-black with purple neon base
internal val SettingsText = Color(0xFFF3E8FF)        // soft lilac-white
internal val SettingsMuted = Color(0xFFA894C4)       // muted neon lavender
internal val SettingsAccent = Color(0xFFFF9EC8)      // soft pink accent
internal val SettingsPill = Color(0xFF1A1230)        // deep neon purple pill
internal val SettingsCard = Color(0xFF140C24)        // dark card
internal val SettingsCardSoft = Color(0xFF1C1233)    // slightly lifted card
internal val PinkBtn = Color(0xFFFFB6D9)             // soft pink button
internal val PinkBtnDark = Color(0xFF2A1030)         // text on pink
internal val SwitchTrackOn = Color(0xFFFF9EC8)       // soft pink track ON
internal val SwitchTrackOff = Color(0xFF2A2040)      // dark neon track OFF
internal val SwitchThumb = Color(0xFFFFE6F2)         // soft pink-white thumb

internal enum class SettingsPage {
    Main, Productivity, Themes, ThemesMy, ThemesReady, ThemesCommunity,
    ThemesEdit, ThemesWallpaper, Help, Advanced, HiddenApps, Backup, Guide,
    FlowerPetal, About
}

@Composable
internal fun SettingsScreen(
    pageState: MutableState<SettingsPage>,
    settings: LauncherSettings,
    hiddenApps: List<AppInfo>,
    onUnhideApp: (String) -> Unit,
    onBack: () -> Unit,
    onOpenWidgets: () -> Unit = {}
) {
    var page by pageState
    var guideFrom by rememberSaveable { mutableStateOf(SettingsPage.Help) }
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
                    settings = settings,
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
                    onDone = { themeName ->
                        val saved = settings.saveCurrentThemeAs(themeName)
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
internal fun MainSettingsPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onOpen: (SettingsPage) -> Unit,
    version: String
) {
    val context = LocalContext.current
    var showOwnerNameDialog by remember { mutableStateOf(false) }
    var ownerNameDraft by remember(settings.ownerName) { mutableStateOf(settings.ownerName) }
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
        NavSectionLabel("PERSONALIZATION")
        NavCard {
            NavItem(
                icon = Icons.Outlined.Edit,
                title = "Sapaan & Nama Pemilik",
                subtitle = if (settings.ownerName.isBlank()) "Atur nama yang tampil di layar utama" else "Sapaan untuk ${settings.ownerName}",
                onClick = {
                    ownerNameDraft = settings.ownerName
                    showOwnerNameDialog = true
                }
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

    if (showOwnerNameDialog) {
        AlertDialog(
            onDismissRequest = { showOwnerNameDialog = false },
            title = { Text("Nama pemilik perangkat", color = SettingsText) },
            text = {
                Column {
                    Text(
                        "Nama ini akan ditampilkan bersama sapaan waktu di layar utama.",
                        color = SettingsMuted,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = ownerNameDraft,
                        onValueChange = { ownerNameDraft = it.take(40) },
                        singleLine = true,
                        label = { Text("Nama pemilik") },
                        placeholder = { Text("Contoh: Azka") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    settings.updateOwnerName(ownerNameDraft)
                    showOwnerNameDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showOwnerNameDialog = false }) { Text("Batal") }
            },
            containerColor = SettingsCard,
            titleContentColor = SettingsText,
            textContentColor = SettingsMuted
        )
    }
}
