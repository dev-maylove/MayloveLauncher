package com.maylove.launcher.launcher

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maylove.launcher.BuildConfig
import com.maylove.launcher.settings.LauncherSettings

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
    ThemesEdit, ThemesWallpaper, Help, Advanced
}

@Composable
fun SettingsScreen(settings: LauncherSettings, onBack: () -> Unit, onOpenWidgets: () -> Unit = {}) {
    var page by remember { mutableStateOf(SettingsPage.Main) }
    val context = LocalContext.current

    BackHandler {
        page = when (page) {
            SettingsPage.Main -> { onBack(); return@BackHandler }
            SettingsPage.ThemesMy, SettingsPage.ThemesReady, SettingsPage.ThemesCommunity,
            SettingsPage.ThemesEdit, SettingsPage.ThemesWallpaper -> SettingsPage.Themes
            SettingsPage.Help -> SettingsPage.Main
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
                    onBack = { page = SettingsPage.Main },
                    onOpenNotificationAccess = {
                        safeStart(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    onOpenWidgets = onOpenWidgets
                )
                SettingsPage.Themes -> ThemesHubPage(
                    onBack = { page = SettingsPage.Main },
                    onOpen = { page = it }
                )
                SettingsPage.ThemesMy -> MyThemesPage(
                    onBack = { page = SettingsPage.Themes },
                    onPickReady = { page = SettingsPage.ThemesReady },
                    onCreate = { page = SettingsPage.ThemesEdit }
                )
                SettingsPage.ThemesReady -> ReadyMadeThemesPage(
                    onBack = { page = SettingsPage.Themes },
                    onApply = {
                        Toast.makeText(context, "Theme applied (preview)", Toast.LENGTH_SHORT).show()
                        page = SettingsPage.Themes
                    }
                )
                SettingsPage.ThemesCommunity -> CommunityThemesPage(
                    onBack = { page = SettingsPage.Themes }
                )
                SettingsPage.ThemesEdit -> EditThemePage(
                    settings = settings,
                    onBack = { page = SettingsPage.Themes },
                    onWallpaper = { page = SettingsPage.ThemesWallpaper },
                    onDone = {
                        Toast.makeText(context, "Theme saved", Toast.LENGTH_SHORT).show()
                        page = SettingsPage.Themes
                    }
                )
                SettingsPage.ThemesWallpaper -> WallpaperPickerPage(
                    onBack = { page = SettingsPage.ThemesEdit }
                )
                SettingsPage.Help -> HelpFeedbackPage(
                    onBack = { page = SettingsPage.Main }
                )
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
                    }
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
                icon = Icons.Outlined.StarOutline,
                title = "MaYlove Pro",
                subtitle = "Try for 7 days",
                accent = true,
                onClick = {
                    Toast.makeText(context, "MaYlove Pro coming soon", Toast.LENGTH_SHORT).show()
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
                icon = Icons.Outlined.Groups,
                title = "Community",
                subtitle = "Tips and home screen ideas",
                onClick = {
                    Toast.makeText(context, "Community coming soon", Toast.LENGTH_SHORT).show()
                }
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
        MenuRow(Icons.Outlined.FavoriteBorder, "Community Themes", "Discover themes made by our community") {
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
private fun MyThemesPage(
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

// ---- Ready-made theme apply preview ----

@Composable
private fun ReadyMadeThemesPage(onBack: () -> Unit, onApply: () -> Unit) {
    val samples = listOf(
        Color(0xFF1A237E) to Color(0xFF7C4DFF),
        Color(0xFF4A148C) to Color(0xFFE040FB),
        Color(0xFF004D40) to Color(0xFF00BFA5),
        Color(0xFFB71C1C) to Color(0xFFFF5252)
    )
    var selected by remember { mutableStateOf(0) }

    Box(Modifier.fillMaxSize()) {
        RoundBack(onBack, Modifier.padding(start = 20.dp, top = 12.dp))

        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .fillMaxWidth(0.72f)
                    .aspectRatio(0.48f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(samples[selected].first, samples[selected].second)
                        )
                    )
                    .border(2.dp, Color.White.copy(0.2f), RoundedCornerShape(28.dp))
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("9:41", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Light)
                    Text("Fri, Dec 4", color = Color.White.copy(0.7f), fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    listOf("WhatsApp", "WA Business", "Mobile Legends", "Mises").forEach {
                        Text(it, color = Color.White.copy(0.9f), fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                samples.forEachIndexed { i, (a, b) ->
                    Box(
                        Modifier
                            .size(if (i == selected) 36.dp else 28.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(a, b)))
                            .border(
                                if (i == selected) 2.dp else 0.dp,
                                Color.White,
                                CircleShape
                            )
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
                    .clickable(onClick = onApply)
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

// ---- Community themes sheet ----

@Composable
private fun CommunityThemesPage(onBack: () -> Unit) {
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
            Text("Community Themes", color = SettingsText, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Text(
                "Share themes you've built, or use and remix themes from our community.",
                color = SettingsMuted,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )
            CommunityCard(Icons.Outlined.Groups, "Browse Community", "Discover what others created and download their shared themes") {
                Toast.makeText(context, "Community browser coming soon", Toast.LENGTH_SHORT).show()
            }
            CommunityCard(Icons.Outlined.Share, "Share Current Theme", "Export your theme to share it with others") {
                Toast.makeText(context, "Export coming soon", Toast.LENGTH_SHORT).show()
            }
            CommunityCard(Icons.Outlined.Download, "Import Community Theme", "Add downloaded themes to My Themes to use them yourself") {
                Toast.makeText(context, "Import coming soon", Toast.LENGTH_SHORT).show()
            }
            CommunityCard(Icons.Outlined.HelpOutline, "Need Help?", "Read our step-by-step guide to theme sharing") {
                Toast.makeText(context, "Help guide coming soon", Toast.LENGTH_SHORT).show()
            }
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
            Icon(Icons.Outlined.Check, null, tint = PinkBtnDark, modifier = Modifier.size(22.dp))
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 64.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .fillMaxWidth(0.78f)
                    .weight(1f)
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color(0xFF4A1010))
                    .border(3.dp, Color.White.copy(0.85f), RoundedCornerShape(32.dp))
            ) {
                Column(Modifier.padding(22.dp)) {
                    Text("9:43", color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Light)
                    Text("Fri, Dec 4", color = Color.White.copy(0.75f), fontSize = 13.sp)
                    Spacer(Modifier.height(18.dp))
                    listOf("WhatsApp", "WA Business", "Mobile Legends: Bang Bang", "Mises").forEach {
                        Text(it, color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(vertical = 6.dp))
                    }
                }
                // Fake alphabet rail
                Column(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp, top = 80.dp, bottom = 80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    "★ABCDEFGHIJKLMNOPQRSTUVWXYZ".forEach { c ->
                        Text(c.toString(), color = Color.White.copy(0.55f), fontSize = 8.sp)
                    }
                }
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x55FFFFFF))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Can't Show Wallpaper", color = Color.White, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            // Bottom toolbar
            Row(
                Modifier
                    .clip(RoundedCornerShape(28.dp))
                    .background(PinkBtn)
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ToolbarIcon(Icons.Outlined.Image, onWallpaper)
                ToolbarIcon(Icons.Outlined.AccessTime) {}
                ToolbarIcon(Icons.Outlined.TextFields) {
                    settings.updateShowIcons(!settings.showIcons)
                }
                ToolbarIcon(Icons.Outlined.Brush) {}
                ToolbarIcon(Icons.Outlined.MoreHoriz) {}
            }
        }
    }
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

private data class WallpaperCategory(val name: String, val colors: List<Color>)

@Composable
private fun WallpaperPickerPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val categories = listOf(
        WallpaperCategory("Abstract", listOf(Color(0xFF1A1A1A), Color(0xFF444444))),
        WallpaperCategory("Animals", listOf(Color(0xFF3E2723), Color(0xFFFF8A65))),
        WallpaperCategory("Anime", listOf(Color(0xFF1B5E20), Color(0xFFAED581))),
        WallpaperCategory("Cyberpunk", listOf(Color(0xFF4A148C), Color(0xFFE040FB))),
        WallpaperCategory("Design", listOf(Color(0xFF3E2723), Color(0xFF8D6E63))),
        WallpaperCategory("Dreamscapes", listOf(Color(0xFF01579B), Color(0xFF81D4FA))),
        WallpaperCategory("Fantasy", listOf(Color(0xFF311B92), Color(0xFF7C4DFF))),
        WallpaperCategory("Fluid", listOf(Color(0xFF0D47A1), Color(0xFF42A5F5)))
    )

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "Choose Wallpaper",
            color = SettingsAccent,
            fontSize = 26.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 28.dp)
        )

        // Choose from photos
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(SettingsCard)
                .clickable {
                    try {
                        // Buka picker / pengaturan wallpaper sistem
                        context.startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
                    } catch (_: Exception) {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_PICK).apply { type = "image/*" }
                            )
                        } catch (_: Exception) {
                            Toast.makeText(context, "Cannot open photo picker", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PinkBtn),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Image, null, tint = PinkBtnDark)
            }
            Spacer(Modifier.width(14.dp))
            Text("Choose From Your Photos", color = SettingsText, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = SettingsMuted)
        }

        Spacer(Modifier.height(20.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(categories) { cat ->
                Box(
                    Modifier
                        .aspectRatio(1.35f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(cat.colors))
                        .clickable {
                            Toast.makeText(
                                context,
                                "${cat.name} pack coming soon — use Photos for now",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                ) {
                    Row(
                        Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Folder, null, tint = Color.White.copy(0.9f), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(cat.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

// ---- Productivity ----

@Composable
private fun ProductivityPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenWidgets: () -> Unit
) {
    val context = LocalContext.current

    fun openCategory(category: String, fallback: Intent? = null, message: String) {
        val intent = try {
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category)
        } catch (_: Exception) { fallback }
        try {
            if (intent != null) context.startActivity(intent)
            else Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            if (fallback != null && fallback !== intent) {
                try { context.startActivity(fallback); return }
                catch (_: Exception) { }
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun openSystem(action: String, message: String) {
        try { context.startActivity(Intent(action)) }
        catch (_: Exception) { Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SubPageHeader("Productivity", onBack)

        SectionHeader("Instant Access")
        NavRow(Icons.Outlined.Notifications, "Home Screen Notifications", "Buka izin akses notifikasi Android") {
            onOpenNotificationAccess()
        }
        NavRow(Icons.Outlined.CalendarToday, "Calendar Agenda", "Buka aplikasi kalender di perangkat") {
            openCategory(
                Intent.CATEGORY_APP_CALENDAR,
                Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time")),
                "Tidak ada aplikasi kalender yang tersedia"
            )
        }
        NavRow(Icons.Outlined.CalendarToday, "Calendar Preview", "Lihat agenda melalui aplikasi kalender") {
            openCategory(Intent.CATEGORY_APP_CALENDAR, null, "Aplikasi kalender tidak ditemukan")
        }
        NavRow(Icons.Outlined.Cloud, "Weather Forecast", "Buka prakiraan cuaca") {
            safeStart(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=weather")))
        }
        NavRow(Icons.Outlined.PlayArrow, "Media Player", "Buka pemutar media yang tersedia") {
            openCategory(Intent.CATEGORY_APP_MUSIC, null, "Tidak ada pemutar musik yang tersedia")
        }
        NavRow(Icons.Outlined.MusicNote, "Music Apps", "Tampilkan aplikasi musik di perangkat") {
            openCategory(Intent.CATEGORY_APP_MUSIC, null, "Tidak ada aplikasi musik yang tersedia")
        }

        SectionHeader("Digital Wellbeing")
        NavRow(Icons.Outlined.Timer, "Usage Breaker", "Kelola batas dan waktu penggunaan aplikasi Android") {
            openSystem(Settings.ACTION_USAGE_ACCESS_SETTINGS, "Pengaturan penggunaan aplikasi tidak tersedia")
        }
        NavRow(Icons.Outlined.Notifications, "Notification Summary", "Kelola akses dan notifikasi aplikasi") {
            onOpenNotificationAccess()
        }

        SectionHeader("App Organization")
        NavRow(Icons.Outlined.VisibilityOff, "Hide Apps", "Kelola aplikasi dari pengaturan Android") {
            openSystem(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS, "Pengaturan aplikasi tidak tersedia")
        }
        NavRow(Icons.Outlined.Folder, "Folders & Pop-Ups", "Kelola aplikasi dan notifikasi pop-up") {
            openSystem(Settings.ACTION_APP_NOTIFICATION_SETTINGS, "Pengaturan notifikasi tidak tersedia")
        }
        NavRow(Icons.Outlined.StarOutline, "Suggest Often-Used Apps", "Atur izin Usage Access untuk rekomendasi aplikasi") {
            openSystem(Settings.ACTION_USAGE_ACCESS_SETTINGS, "Pengaturan penggunaan tidak tersedia")
        }
        NavRow(Icons.Outlined.Timer, "Sort App List by Usage", "Buka izin Usage Access Android") {
            openSystem(Settings.ACTION_USAGE_ACCESS_SETTINGS, "Pengaturan penggunaan tidak tersedia")
        }

        SectionHeader("Smart Search")
        NavRow(Icons.Outlined.Search, "Smart Search", "Cari di web menggunakan browser") {
            safeStart(context, Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=")))
        }

        SectionHeader("Shortcuts & Gestures")
        NavRow(Icons.Outlined.Apps, "MaYlove Button", "Buka pengaturan pintasan dan asisten perangkat") {
            try { context.startActivity(Intent(Intent.ACTION_ASSIST)) }
            catch (_: Exception) { openSystem(Settings.ACTION_SETTINGS, "Pengaturan tidak tersedia") }
        }
        NavRow(Icons.Outlined.Lock, "Quick Lock", "Atur kunci layar dan keamanan perangkat") {
            openSystem(Settings.ACTION_SECURITY_SETTINGS, "Pengaturan keamanan tidak tersedia")
        }

        SectionHeader("Advanced")
        NavRow(Icons.Outlined.Widgets, "Manage Widgets", "Add, preview, and remove Android widgets", onOpenWidgets)
        NavRow(Icons.Outlined.BatteryStd, "Show Battery Percentage", "Atur tampilan persentase baterai Android") {
            openSystem(Settings.ACTION_DISPLAY_SETTINGS, "Pengaturan tampilan tidak tersedia")
        }
        NavRow(Icons.Outlined.ScreenRotation, "Allow Home Screen Rotation", "Atur rotasi layar perangkat") {
            openSystem(Settings.ACTION_DISPLAY_SETTINGS, "Pengaturan tampilan tidak tersedia")
        }
        ToggleRow(
            Icons.Outlined.Vibration,
            "Allow Haptic Feedback",
            "Getaran halus saat memilih huruf dan membuka aplikasi",
            checked = settings.allowHaptic,
            onChange = { settings.updateAllowHaptic(it) }
        )
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun HelpFeedbackPage(onBack: () -> Unit) {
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
            "Learn how to use MaYlove Launcher's features"
        ) {
            Toast.makeText(
                context,
                "How-To:\n• Tap alphabet to jump\n• Long-press app for menu\n• Double-tap home for all apps\n• Favorites via long-press",
                Toast.LENGTH_LONG
            ).show()
        }

        MenuRow(
            Icons.Outlined.Groups,
            "Ask our community",
            "Join our community for assistance, useful tips, and creative home screen ideas"
        ) {
            Toast.makeText(context, "Community coming soon", Toast.LENGTH_SHORT).show()
        }

        MenuRow(
            Icons.Outlined.StarOutline,
            "MaYlove Pro help",
            "Everything about MaYlove Launcher's premium membership"
        ) {
            Toast.makeText(context, "MaYlove Pro help coming soon", Toast.LENGTH_SHORT).show()
        }

        MenuRow(
            Icons.Outlined.Lightbulb,
            "Request a feature",
            "Do you have an idea for MaYlove Launcher?"
        ) {
            openEmail(context, "Feature request — MaYlove Launcher", "Describe your idea:\n\n")
        }

        MenuRow(
            Icons.Outlined.BugReport,
            "Report a bug",
            "Is something not working as it should?"
        ) {
            openEmail(
                context,
                "Bug report — MaYlove Launcher ${BuildConfig.VERSION_NAME}",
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
            "Read through documented issues, features, our design philosophy and more"
        ) {
            Toast.makeText(context, "Help docs coming soon", Toast.LENGTH_SHORT).show()
        }

        MenuRow(
            Icons.Outlined.Email,
            "Contact our support",
            "Get in touch when facing individual or complex issues"
        ) {
            openEmail(context, "Support — MaYlove Launcher", "")
        }

        Spacer(Modifier.height(32.dp))
    }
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
        Toast.makeText(context, "No email app found", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun AdvancedPage(
    settings: LauncherSettings,
    onBack: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        SubPageHeader("Advanced", onBack)

        MenuRow(
            Icons.Outlined.Info,
            "App Info",
            "Version ${BuildConfig.VERSION_NAME}"
        ) { onOpenAppInfo() }

        MenuRow(
            Icons.Outlined.Save,
            "Backup & Restore (Beta)",
            null
        ) {
            Toast.makeText(context, "Backup & Restore coming soon", Toast.LENGTH_SHORT).show()
        }

        MenuRow(
            Icons.Outlined.Description,
            "Changelog",
            null
        ) {
            Toast.makeText(
                context,
                """MaYlove Launcher ${BuildConfig.VERSION_NAME}
• Themes & Productivity menus
• Alphabet index & animations
• Settings redesign""",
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
                Toast.makeText(context, "Cannot open uninstall", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(context, "Restart failed", Toast.LENGTH_SHORT).show()
            }
        }

        Spacer(Modifier.height(28.dp))

        TextLink("Privacy Policy") {
            Toast.makeText(context, "Privacy Policy: no analytics, local data only", Toast.LENGTH_LONG).show()
        }
        TextLink("Terms of Service") {
            Toast.makeText(context, "Terms of Service coming soon", Toast.LENGTH_SHORT).show()
        }
        TextLink("Privacy Settings") {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_PRIVACY_SETTINGS)
                )
            } catch (_: Exception) {
                Toast.makeText(context, "Privacy settings unavailable", Toast.LENGTH_SHORT).show()
            }
        }
        TextLink("Open source licenses") {
            Toast.makeText(
                context,
                "AndroidX Compose, Material Icons, Kotlin — Apache 2.0",
                Toast.LENGTH_LONG
            ).show()
        }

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
        Toast.makeText(context, "Cannot open settings", Toast.LENGTH_SHORT).show()
    }
}
