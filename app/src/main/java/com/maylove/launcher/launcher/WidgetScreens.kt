package com.maylove.launcher.launcher

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.maylove.launcher.widgets.LauncherWidgetHost

@Composable
internal fun WidgetPickerDialog(onDismiss: () -> Unit, onPick: (AppWidgetProviderInfo) -> Unit) {
    val context = LocalContext.current
    val providers = remember {
        AppWidgetManager.getInstance(context).installedProviders
            .sortedBy { it.loadLabel(context.packageManager).toString().lowercase() }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih widget") },
        text = {
            if (providers.isEmpty()) {
                Text("Tidak ada widget yang tersedia.")
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(providers, key = { it.provider.flattenToString() }) { provider ->
                        Column(
                            Modifier.fillMaxWidth().clickable { onPick(provider) }.padding(vertical = 12.dp)
                        ) {
                            Text(provider.loadLabel(context.packageManager).toString(),
                                style = MaterialTheme.typography.titleMedium)
                            Text(provider.provider.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary)
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
}

@Composable
internal fun WidgetScreen(
    host: LauncherWidgetHost,
    ids: List<Int>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit
) {
    val context = LocalContext.current
    val motion = LocalAdaptiveMotion.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    // 20dp padding layar + 12dp padding kartu di kedua sisi.
    val widthDp = LocalConfiguration.current.screenWidthDp - 64
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .statusBarsPadding().navigationBarsPadding().padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Widget", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onAdd) { Text("Tambah") }
        }
        Text("Gunakan tombol kembali untuk kembali ke daftar aplikasi.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(12.dp))
        if (ids.isEmpty()) {
            Text("Belum ada widget. Tekan Tambah untuk memilih widget dari aplikasi yang terpasang.",
                color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 20.dp))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(ids, key = { it }) { id ->
                    // info bernilai null bila aplikasi penyedia sedang diperbarui/dihapus;
                    // widget tetap ditampilkan sebagai placeholder agar bisa dihapus manual.
                    val info = manager.getAppWidgetInfo(id)
                    var dragTiltX by remember(id) { mutableFloatStateOf(0f) }
                    var dragTiltY by remember(id) { mutableFloatStateOf(0f) }
                    val tiltX by androidx.compose.animation.core.animateFloatAsState(
                        if (motion.enable3d) dragTiltX else 0f,
                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = motion.springStiffness),
                        label = "widget-tilt-x"
                    )
                    val tiltY by androidx.compose.animation.core.animateFloatAsState(
                        if (motion.enable3d) dragTiltY else 0f,
                        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = motion.springStiffness),
                        label = "widget-tilt-y"
                    )
                    val glassShape = RoundedCornerShape(22.dp)
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(glassShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xCC38244F),
                                        Color(0xB51B142B),
                                        Color(0xCC24152F)
                                    )
                                )
                            )
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(
                                        Color(0x77F3D7FF),
                                        Color(0x22FFFFFF),
                                        Color(0x66FF9FC8)
                                    )
                                ),
                                glassShape
                            )
                            .graphicsLayer {
                                rotationX = if (motion.enable3d) tiltX else 0f
                                rotationY = if (motion.enable3d) tiltY else 0f
                                cameraDistance = 26f * density
                                shadowElevation = if (motion.enable3d && (tiltX != 0f || tiltY != 0f)) 16.dp.toPx() else 3.dp.toPx()
                            }
                            .pointerInput(id, motion.enable3d) {
                                if (!motion.enable3d) return@pointerInput
                                detectDragGestures(
                                    onDrag = { change, _ ->
                                        val nx = (change.position.x / size.width.coerceAtLeast(1) - 0.5f) * (motion.maxTiltDegrees * 2f)
                                        val ny = (change.position.y / size.height.coerceAtLeast(1) - 0.5f) * (motion.maxTiltDegrees * 2f)
                                        dragTiltY = nx.coerceIn(-motion.maxTiltDegrees, motion.maxTiltDegrees)
                                        dragTiltX = (-ny).coerceIn(-motion.maxTiltDegrees, motion.maxTiltDegrees)
                                    },
                                    onDragEnd = {
                                        dragTiltX = 0f
                                        dragTiltY = 0f
                                    },
                                    onDragCancel = {
                                        dragTiltX = 0f
                                        dragTiltY = 0f
                                    }
                                )
                            }
                            .padding(12.dp)
                    ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    info?.loadLabel(context.packageManager)?.toString() ?: "Widget tidak tersedia",
                                    Modifier.weight(1f), style = MaterialTheme.typography.titleSmall
                                )
                                TextButton(onClick = { onRemove(id) }) { Text("Hapus") }
                            }
                            if (info != null) {
                                val density = context.resources.displayMetrics.density
                                val minHeightDp = maxOf((info.minHeight / density).toInt(), 90)
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0x18000000))
                                        .border(1.dp, Color(0x24FFFFFF), RoundedCornerShape(16.dp))
                                        .padding(4.dp)
                                ) {
                                    AndroidView(
                                        factory = { ctx -> host.createView(ctx, id, info) },
                                        update = { view ->
                                            view.updateAppWidgetSize(Bundle(), widthDp, minHeightDp, widthDp, 420)
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 420.dp)
                                    )
                                }
                            }
                        }
                }
            }
        }
    }
}
