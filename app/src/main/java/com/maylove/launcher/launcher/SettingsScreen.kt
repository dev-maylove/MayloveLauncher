package com.maylove.launcher.launcher

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.maylove.launcher.BuildConfig
import com.maylove.launcher.settings.LauncherSettings

@Composable
fun SettingsScreen(settings: LauncherSettings, onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Pengaturan", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(12.dp))

        SectionLabel("Tampilan")
        SwitchItem("Rata kanan", "Posisikan jam dan favorit di sisi kanan", settings.alignEnd) {
            settings.updateAlignEnd(it)
        }
        SwitchItem("Tampilkan ikon", "Tampilkan ikon di samping nama aplikasi", settings.showIcons) {
            settings.updateShowIcons(it)
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Text("Ukuran teks", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Kecil" to 0.85f, "Normal" to 1f, "Besar" to 1.2f).forEach { (label, scale) ->
                    FilterChip(
                        selected = settings.textScale == scale,
                        onClick = { settings.updateTextScale(scale) },
                        label = { Text(label) }
                    )
                }
            }
        }
        HorizontalDivider()

        SectionLabel("Sistem")
        SettingItem("Akses notifikasi", "Titik penanda di aplikasi yang punya notifikasi") {
            safeStart(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        SettingItem("Pengaturan Home", "Pilih aplikasi launcher default") {
            safeStart(context, Intent(Settings.ACTION_HOME_SETTINGS))
        }
        SettingItem("Info aplikasi", "Izin dan detail aplikasi") {
            safeStart(
                context,
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
        }
        Text(
            "Maylove Launcher ${BuildConfig.VERSION_NAME}",
            modifier = Modifier.padding(top = 24.dp),
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
    )
}

@Composable
private fun SwitchItem(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
    HorizontalDivider()
}

@Composable
private fun SettingItem(title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
    }
    HorizontalDivider()
}
