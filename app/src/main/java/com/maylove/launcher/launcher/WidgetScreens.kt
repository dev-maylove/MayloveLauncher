package com.maylove.launcher.launcher

import androidx.compose.foundation.layout.height
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import com.maylove.launcher.ui.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.maylove.launcher.widgets.LauncherWidgetHost

@Composable
internal fun WidgetPickerDialog(onDismiss: () -> Unit, onPick: (AppWidgetProviderInfo) -> Unit) {
    val context = LocalContext.current
    // sortedBy memanggil selector pada setiap perbandingan (O(n log n) loadLabel di main thread).
    // Hitung label sekali per provider, di thread I/O; null = masih memuat.
    val providers by produceState<List<Pair<AppWidgetProviderInfo, String>>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            AppWidgetManager.getInstance(context).installedProviders
                .map { it to it.loadLabel(pm).toString() }
                .sortedBy { it.second.lowercase() }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih widget") },
        text = {
            val list = providers
            if (list == null) {
                Text("Memuat…")
            } else if (list.isEmpty()) {
                Text("Tidak ada widget yang tersedia.")
            } else {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(list, key = { it.first.provider.flattenToString() }) { (provider, label) ->
                        Column(
                            Modifier.fillMaxWidth().clickable { onPick(provider) }.padding(vertical = 12.dp)
                        ) {
                            Text(label, translate = false,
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
    val manager = remember { AppWidgetManager.getInstance(context) }
    // 20dp padding layar + 12dp padding kartu di kedua sisi.
    val widthDp = LocalConfiguration.current.screenWidthDp - 64
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .statusBarsPadding().navigationBarsPadding().padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = com.maylove.launcher.ui.localizedUiText("Kembali"))
            }
            Text("Widget", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onAdd) { Text("Tambah") }
        }
        Text("Gunakan tombol kembali untuk kembali ke Pengaturan.",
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
                    Card(shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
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
                                AndroidView(
                                    factory = { ctx ->
                                        try {
                                            host.createView(ctx, id, info)
                                        } catch (_: RuntimeException) {
                                            // Provider/ID rusak: tampilkan kotak kosong, jangan crash.
                                            AppWidgetHostView(ctx)
                                        }
                                    },
                                    update = { view ->
                                        // Kirim ukuran ke provider hanya bila berubah; update dipanggil di
                                        // setiap recomposition dan tiap panggilan adalah binder ke provider.
                                        val sizeKey = widthDp * 10_000 + minHeightDp
                                        if (view.tag != sizeKey) {
                                            view.tag = sizeKey
                                            try {
                                                view.updateAppWidgetSize(Bundle(), widthDp, minHeightDp, widthDp, 420)
                                            } catch (_: RuntimeException) { }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(minHeightDp.coerceIn(110, 420).dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
