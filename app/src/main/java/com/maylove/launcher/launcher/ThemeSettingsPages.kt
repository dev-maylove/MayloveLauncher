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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp)
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            "Themes",
            color = SettingsText,
            fontSize = 30.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 6.dp)
        )
        Text(
            "Craft the look of your Home screen",
            color = SettingsMuted,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 28.dp)
        )

        PremiumThemeMenuCard(
            icon = Icons.Outlined.AddCircleOutline,
            title = "Create Theme",
            subtitle = "Design accents, background, and dim from scratch",
            onClick = { onOpen(SettingsPage.ThemesEdit) }
        )
        PremiumThemeMenuCard(
            icon = Icons.Outlined.Edit,
            title = "Edit Current Theme",
            subtitle = "Fine-tune the theme that is live on Home",
            onClick = { onOpen(SettingsPage.ThemesEdit) }
        )
        PremiumThemeMenuCard(
            icon = Icons.Outlined.Folder,
            title = "My Themes",
            subtitle = "Your saved creations and imported themes",
            onClick = { onOpen(SettingsPage.ThemesMy) }
        )
        PremiumThemeMenuCard(
            icon = Icons.Outlined.Brush,
            title = "Ready-Made Themes",
            subtitle = "Handcrafted looks — preview and apply in one tap",
            onClick = { onOpen(SettingsPage.ThemesReady) }
        )
        PremiumThemeMenuCard(
            icon = Icons.Outlined.FavoriteBorder,
            title = "Share & Import",
            subtitle = "Send a theme to friends or paste one you received",
            onClick = { onOpen(SettingsPage.ThemesCommunity) }
        )
    }
}

@Composable
private fun PremiumThemeMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(SettingsCardSoft)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PinkBtn.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = PinkBtnDark, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = SettingsText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                color = SettingsMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 3.dp),
                lineHeight = 16.sp
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = SettingsMuted,
            modifier = Modifier.size(22.dp)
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
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(32.dp))
        Text(
            "My Themes",
            color = SettingsText,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 28.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy((-22).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniPhonePreview(Color(0xFFE07A4A), Modifier.width(86.dp).height(156.dp))
            MiniPhonePreview(Color(0xFF6BA3D4), Modifier.width(100.dp).height(180.dp))
            MiniPhonePreview(Color(0xFF5BB8A0), Modifier.width(86.dp).height(156.dp))
        }
        Spacer(Modifier.height(32.dp))
        Text("Nothing here yet", color = SettingsText, fontSize = 22.sp, fontWeight = FontWeight.Medium)
        Text(
            "Save a theme from the studio, import one from a friend,\nor pick a ready-made look to get started.",
            color = SettingsMuted,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp,
            modifier = Modifier.padding(top = 12.dp, bottom = 28.dp)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(PinkBtn)
                .clickable(onClick = onPickReady)
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Brush, null, tint = PinkBtnDark, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Browse ready-made", color = PinkBtnDark, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            "Create your own",
            color = SettingsText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(top = 16.dp)
                .clickable(onClick = onCreate)
                .padding(12.dp)
        )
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
            .padding(bottom = 28.dp)
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            "My Themes",
            color = SettingsText,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 6.dp)
        )
        Text(
            "${settings.myThemes.size} saved · tap Apply to use on Home",
            color = SettingsMuted,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 22.dp)
        )
        settings.myThemes.asReversed().forEach { t ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(SettingsCardSoft)
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(22.dp))
                    .padding(14.dp)
            ) {
                ThemePreview(
                    spec = t,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.55f)
                        .clip(RoundedCornerShape(16.dp)),
                    alignEnd = settings.alignEnd,
                    showIcons = settings.showIcons
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(translate = false, text = t.name, color = SettingsText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("Accent & background saved", color = SettingsMuted, fontSize = 12.sp)
                    }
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
                                    com.maylove.launcher.ui.localizedUiText("Tema “${t.name}” diterapkan"),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Delete",
                        color = SettingsMuted,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clickable { settings.deleteTheme(t.id) }
                            .padding(8.dp)
                    )
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                .clickable(onClick = onCreate)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Create new theme", color = SettingsText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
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

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            "Ready-Made",
            color = SettingsText,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            theme.name,
            color = SettingsMuted,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
        )
        AnimatedContent(
            targetState = theme,
            transitionSpec = {
                (fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(180, easing = FastOutSlowInEasing)))
            },
            label = "ready-theme-preview",
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .aspectRatio(0.52f)
        ) { animatedTheme ->
            ThemePreview(
                spec = animatedTheme,
                modifier = Modifier.fillMaxSize(),
                alignEnd = settings.alignEnd,
                showIcons = settings.showIcons
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ReadyThemes.forEachIndexed { i, t ->
                Box(
                    Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable { selected = i },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(if (i == selected) 38.dp else 30.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(t.top), Color(t.bottom))))
                            .border(
                                if (i == selected) 2.dp else 1.dp,
                                if (i == selected) Color.White else Color.White.copy(alpha = 0.35f),
                                CircleShape
                            )
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(PinkBtn)
                .clickable {
                    settings.applyTheme(theme)
                    onApplied(theme)
                }
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Apply theme", color = PinkBtnDark, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Pratinjau Home dengan nilai tema sungguhan (aksen, gradien, redup). */
@Composable
internal fun ThemePreview(spec: ThemeSpec, modifier: Modifier = Modifier, alignEnd: Boolean = false, showIcons: Boolean = true) {
    val shape = RoundedCornerShape(26.dp)
    val colorSpec = tween<Color>(durationMillis = 340, easing = FastOutSlowInEasing)
    val accent by animateColorAsState(Color(spec.accent), colorSpec, label = "theme-preview-accent")
    val topWash by animateColorAsState(
        Color(spec.top).copy(alpha = spec.dim), colorSpec, label = "theme-preview-top"
    )
    val bottomWash by animateColorAsState(
        Color(spec.bottom).copy(alpha = spec.dim), colorSpec, label = "theme-preview-bottom"
    )
    Box(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF2A2A3C), Color(0xFF12121A))))
            .border(1.5.dp, Color.White.copy(alpha = 0.16f), shape)
    ) {
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(topWash, bottomWash)))
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 14.dp, top = 18.dp),
            horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start
        ) {
            Text("9:41", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
            Text("Fri, Dec 4", color = Color.White.copy(0.72f), fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            listOf("WhatsApp", "Chrome", "Camera", "Music").forEach { appName ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                    if (showIcons) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(accent.copy(alpha = 0.95f)))
                        Spacer(Modifier.width(7.dp))
                    }
                    Text(appName, color = Color.White.copy(0.92f), fontSize = 13.sp)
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
                    fontSize = if (c == 'C') 12.sp else 8.sp,
                    fontWeight = if (c == 'C') FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
internal fun CommunityThemesPage(settings: LauncherSettings, onBack: () -> Unit, onOpenGuide: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(bottom = 28.dp)
    ) {
        Spacer(Modifier.height(28.dp))
        Text(
            "Share & Import",
            color = SettingsText,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Text(
            "Send your look as text, or paste a theme code into My Themes.",
            color = SettingsMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 6.dp, bottom = 24.dp)
        )
        CommunityCard(Icons.Outlined.Share, "Share current theme", "Send the live theme via messages or email") {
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
        CommunityCard(Icons.Outlined.Save, "Copy current theme", "Copy the live theme code to the clipboard") {
            val text = settings.currentTheme("Tema ${settings.myThemes.size + 1}").toShareText()
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("MaYlove Theme", text))
            Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tema disalin ke clipboard"), Toast.LENGTH_SHORT).show()
        }
        CommunityCard(Icons.Outlined.Download, "Import theme", "Paste a theme code from the clipboard into My Themes") {
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            val spec = parseShareText(text)
            if (spec != null) {
                settings.addTheme(spec)
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tema “${spec.name}” ditambahkan ke My Themes"), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Tidak ada tema valid di clipboard"), Toast.LENGTH_SHORT).show()
            }
        }
        CommunityCard(Icons.AutoMirrored.Outlined.HelpOutline, "Need help?", "How themes work in MaYlove Launcher", onOpenGuide)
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
    onDone: (String) -> Unit
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var themeName by remember { mutableStateOf("Tema ${settings.myThemes.size + 1}") }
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
        Spacer(Modifier.height(28.dp))
        Text(
            "Theme Studio",
            color = SettingsText,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold
        )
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
            showIcons = settings.showIcons
        )

        Spacer(Modifier.height(22.dp))
        EditLabel("Accent color")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccentChoices.forEach { color ->
                val selected = settings.themeAccent == color
                Box(
                    Modifier.size(42.dp).clip(CircleShape).clickable { settings.updateThemeAccent(color) },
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
                        .clickable { settings.updateThemeDim(value) }
                        .padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(
            Modifier
                .clip(RoundedCornerShape(28.dp))
                .background(SettingsCardSoft)
                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(28.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
            "Wallpaper · Icons: ${if (settings.showIcons) "on" else "off"} · Align end: ${if (settings.alignEnd) "on" else "off"}",
            color = SettingsMuted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 8.dp)
        )

        Spacer(Modifier.height(28.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(PinkBtn)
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
            .size(42.dp)
            .clip(CircleShape)
            .background(if (selected) Color.White.copy(alpha = .48f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = PinkBtnDark, modifier = Modifier.size(24.dp))
    }
}

// ---- Choose Wallpaper ----

internal data class WallpaperCategory(val name: String, val colors: List<Color>, val style: String)

@Composable
internal fun WallpaperPickerPage(settings: LauncherSettings, onBack: () -> Unit) {
    val context = LocalContext.current
    var pendingUri by remember { mutableStateOf<String?>(null) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var previewPhoto by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun releaseWallpaper(old: String?) {
        WallpaperImageStore.releasePersistableGrant(context, old)
        WallpaperImageStore.deletePrivateCopy(context, old)
    }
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
        // Kisi biasa: tingginya mengikuti isi di semua ukuran layar (halaman sudah bisa digulir).
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            categories.withIndex().chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { (index, cat) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(SettingsCard)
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
        SettingsSwitchRow(
            "Kurangi gerakan",
            "Matikan parallax/animasi berat untuk perangkat lemah atau preferensi aksesibilitas",
            settings.reduceMotion,
            settings::updateReduceMotion
        )
        if (settings.customWallpaperUri != null || settings.wallpaperPreset >= 0) {
            Text("Kembalikan wallpaper bawaan", color = SettingsAccent, modifier = Modifier.clickable {
                releaseWallpaper(settings.customWallpaperUri)
                settings.updateWallpaperUri(null); settings.updateWallpaperPreset(-1)
                WallpaperImageStore.cleanupOrphanedPrivateCopies(context.applicationContext, null)
            }.padding(vertical=14.dp))
        }
        Spacer(Modifier.height(24.dp))
    }

    if (previewPhoto && pendingUri != null) {
        val photoUri = pendingUri!!
        WallpaperPhotoEditorDialog(
            uriText = photoUri,
            onDismiss = { previewPhoto = false; pendingUri = null },
            onApply = { scale, offsetX, offsetY, viewport ->
                val previous = settings.customWallpaperUri
                previewPhoto = false
                pendingUri = null
                scope.launch {
                    val stored = withContext(Dispatchers.IO) {
                        WallpaperImageStore.persistCropped(
                            context.applicationContext, Uri.parse(photoUri), scale,
                            offsetX, offsetY, viewport.width, viewport.height
                        )
                    }?.toString()
                    if (stored != null) {
                        // updateWallpaperUri() already selects the custom-photo mode and
                        // persists preset=-1. Calling updateWallpaperPreset(-1) here would
                        // clear the just-saved URI and silently restore the default artwork.
                        settings.updateWallpaperUri(stored)
                        if (previous != stored) releaseWallpaper(previous)
                        WallpaperImageStore.cleanupOrphanedPrivateCopies(
                            context.applicationContext,
                            stored
                        )
                    }
                    Toast.makeText(context, com.maylove.launcher.ui.localizedUiText(
                        if (stored != null) "Wallpaper diterapkan" else "Gagal memakai foto ini"
                    ), Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    if (previewIndex != null && !previewPhoto) {
        val index = previewIndex!!.coerceIn(categories.indices)
        val cat = categories[index]
        WallpaperPresetPreviewDialog(
            category = cat,
            onDismiss = { previewIndex = null },
            onApply = {
                previewIndex = null
                val previous = settings.customWallpaperUri
                settings.updateWallpaperUri(null)
                settings.updateWallpaperPreset(index)
                releaseWallpaper(previous)
                Toast.makeText(context, com.maylove.launcher.ui.localizedUiText("Wallpaper diterapkan"), Toast.LENGTH_SHORT).show()
            }
        )
    }

}

@Composable
private fun WallpaperPresetPreviewDialog(
    category: WallpaperCategory,
    onDismiss: () -> Unit,
    onApply: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
        }
        androidx.activity.compose.BackHandler(enabled = true, onBack = onDismiss)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(category.colors))) {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = .24f), Color.Transparent),
                        radius = 1100f
                    )
                )
            )
            // Simulated home-screen content makes the preview representative of the launcher.
            Column(
                Modifier.fillMaxSize().padding(horizontal = 30.dp).statusBarsPadding()
                    .padding(top = 42.dp, bottom = 26.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    ToolbarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onClick = onDismiss)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Preview wallpaper", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text(category.name, color = Color.White.copy(alpha = .78f), fontSize = 12.sp)
                    }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                    Text("9:41", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
                    Text("Kamis, 17 Desember", color = Color.White.copy(alpha = .8f), fontSize = 13.sp)
                    Spacer(Modifier.height(42.dp))
                    listOf("WhatsApp", "Chrome", "Kamera", "Musik").forEach { app ->
                        Text(app, color = Color.White.copy(alpha = .9f), fontSize = 18.sp,
                            modifier = Modifier.padding(vertical = 9.dp))
                    }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("MaYlove Launcher", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = .7f))
                        ) { Text("Batal", color = Color.White) }
                        androidx.compose.material3.Button(
                            onClick = onApply,
                            modifier = Modifier.weight(1f),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = Color.White, contentColor = Color(0xFF24133A)
                            )
                        ) { Text("Terapkan") }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallpaperPhotoEditorDialog(
    uriText: String,
    onDismiss: () -> Unit,
    onApply: (Float, Float, Float, IntSize) -> Unit
) {
    val context = LocalContext.current
    // Keep loading and decode failure distinct: a broken/provider-revoked URI must
    // not leave the editor showing an endless "Loading photo…" state.
    val bitmapResult by androidx.compose.runtime.produceState<Result<android.graphics.Bitmap?>?>(null, uriText) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                // EXIF-aware decode keeps editor orientation consistent with final crop.
                val uri = Uri.parse(uriText)
                val (reqW, reqH) = WallpaperImageStore.screenRequestSize(context, qualityFactor = 2f)
                WallpaperImageStore.decodeOrientedBitmap(
                    context,
                    uri,
                    maxEdge = maxOf(reqW, reqH)
                )
            }
        }
    }
    val bitmap = bitmapResult?.getOrNull()
    var scale by remember(uriText) { mutableStateOf(1f) }
    var offsetX by remember(uriText) { mutableStateOf(0f) }
    var offsetY by remember(uriText) { mutableStateOf(0f) }
    var viewport by remember(uriText) { mutableStateOf(IntSize.Zero) }
    val gestureState = rememberTransformableState { zoom, pan, _ ->
        val nextScale = (scale * zoom).coerceIn(1f, 5f)
        scale = nextScale
        val maxX = viewport.width * (nextScale - 1f) / 2f
        val maxY = viewport.height * (nextScale - 1f) / 2f
        offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
        offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false
    )) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
            controller?.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
        }
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            val loaded = bitmap
            if (loaded != null) {
                Image(
                    bitmap = loaded.asImageBitmap(), contentDescription = "Atur posisi wallpaper",
                    contentScale = ContentScale.Crop,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
                    modifier = Modifier.fillMaxSize()
                        .onSizeChanged { viewport = it }
                        .graphicsLayer {
                            scaleX = scale; scaleY = scale
                            translationX = offsetX; translationY = offsetY
                        }
                        .transformable(gestureState)
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (bitmapResult == null) "Memuat foto…" else "Tidak dapat memuat foto",
                        color = Color.White
                    )
                }
            }
            // Soft scrims keep controls readable without shrinking the wallpaper preview.
            Box(Modifier.fillMaxWidth().height(150.dp).align(Alignment.TopCenter)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.62f), Color.Transparent))))
            Box(Modifier.fillMaxWidth().height(190.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha=.78f)))))
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal=18.dp, vertical=12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                ToolbarIcon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onClick = onDismiss)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Atur wallpaper", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    Text("Geser untuk memindahkan · cubit untuk zoom", color = Color.White.copy(alpha=.8f), fontSize = 11.sp)
                }
                TextButton(onClick = { scale = 1f; offsetX = 0f; offsetY = 0f }) {
                    Text("Reset", color = Color.White)
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Zoom ${(scale * 100).toInt()}%", color = Color.White, fontSize = 12.sp)
                Slider(value = scale, onValueChange = { scale = it }, valueRange = 1f..5f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Batal", color = Color.White, fontSize = 16.sp)
                    }
                    androidx.compose.material3.Button(
                        onClick = { if (loaded != null && viewport.width > 0 && viewport.height > 0) onApply(scale, offsetX, offsetY, viewport) },
                        enabled = loaded != null && viewport.width > 0 && viewport.height > 0,
                        modifier = Modifier.weight(1f)
                    ) { Text("Terapkan", fontSize = 16.sp) }
                }
            }
        }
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
