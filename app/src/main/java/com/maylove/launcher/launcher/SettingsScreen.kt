package com.maylove.launcher.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.maylove.launcher.BuildConfig

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Pengaturan", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(18.dp))
        SettingItem("Akses notifikasi", "Kelola izin Notification Listener") {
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
private fun SettingItem(title: String, subtitle: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 16.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }
    HorizontalDivider()
}

/** Beberapa perangkat/OEM tidak menyediakan semua layar pengaturan; jangan crash. */
private fun safeStart(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Layar pengaturan ini tidak tersedia di perangkat Anda.", Toast.LENGTH_SHORT).show()
    }
}
