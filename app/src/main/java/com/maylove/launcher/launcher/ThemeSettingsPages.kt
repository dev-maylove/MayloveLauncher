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
