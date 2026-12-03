package com.maylove.launcher.launcher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.LruCache
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.maylove.launcher.apps.AppInfo
import com.maylove.launcher.settings.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Satu baris aplikasi berupa teks (ikon opsional). Ketuk = buka, tahan = menu.
 * [large] dipakai untuk daftar favorit di home (huruf besar), selain itu untuk daftar semua aplikasi.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AppEntry(
    app: AppInfo,
    isFavorite: Boolean,
    settings: LauncherSettings,
    notificationCount: Int,
    large: Boolean,
    onLaunch: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMove: ((Int) -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }

    Box {
        Row(
            (if (large) Modifier else Modifier.fillMaxWidth())
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onLaunch,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    }
                )
                .padding(vertical = if (large) 10.dp else 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (settings.showIcons) {
                AppIcon(app.packageName, if (large) 38.dp else 34.dp)
                Spacer(Modifier.width(14.dp))
            }
            Text(
                app.label,
                color = Color.White,
                fontSize = ((if (large) 30f else 20f) * settings.textScale).sp,
                fontWeight = if (large) FontWeight.Light else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (notificationCount > 0) {
                Spacer(Modifier.width(10.dp))
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit") },
                onClick = { menuOpen = false; onToggleFavorite() }
            )
            if (isFavorite && onMove != null) {
                DropdownMenuItem(text = { Text("Naikkan") }, onClick = { menuOpen = false; onMove(-1) })
                DropdownMenuItem(text = { Text("Turunkan") }, onClick = { menuOpen = false; onMove(1) })
            }
            DropdownMenuItem(
                text = { Text("Info aplikasi") },
                onClick = {
                    menuOpen = false
                    safeStart(
                        context,
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${app.packageName}")
                        }
                    )
                }
            )
            if (!app.isSystemApp) {
                DropdownMenuItem(
                    text = { Text("Copot pemasangan") },
                    onClick = {
                        menuOpen = false
                        safeStart(context, Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}")))
                    }
                )
            }
        }
    }
}

private val iconCache = LruCache<String, ImageBitmap>(200)

@Composable
internal fun AppIcon(packageName: String, size: Dp) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(iconCache.get(packageName), packageName) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    context.packageManager.getApplicationIcon(packageName).toBitmap(96, 96).asImageBitmap()
                }.getOrNull()
            }?.also { iconCache.put(packageName, it) }
        }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(size))
    } else {
        Box(Modifier.size(size))
    }
}

internal fun launchApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Tidak dapat membuka aplikasi.", Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) {
        Toast.makeText(context, "Tidak dapat membuka aplikasi.", Toast.LENGTH_SHORT).show()
    }
}

/** Beberapa perangkat/OEM tidak menyediakan semua layar sistem; jangan crash. */
internal fun safeStart(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Layar ini tidak tersedia di perangkat Anda.", Toast.LENGTH_SHORT).show()
    } catch (e: SecurityException) {
        Toast.makeText(context, "Akses ke layar ini ditolak oleh perangkat.", Toast.LENGTH_SHORT).show()
    }
}
