package com.maylove.launcher.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.maylove.launcher.ui.Text

/** Dialog panduan izin dua langkah. Teks sudah dalam bahasa yang dipilih pemanggil. */
@Composable
internal fun PremiumGuideDialog(
    icon: ImageVector,
    step: Int,
    stepLabel: String,
    title: String,
    instructions: List<String>,
    note: String,
    confirm: String,
    dismiss: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val gradient = Brush.horizontalGradient(listOf(Color(0xFFFF9EC8), Color(0xFFB388FF)))
    val shape = RoundedCornerShape(28.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF241740), Color(0xFF120B22))))
                .border(1.dp, Color.White.copy(alpha = 0.12f), shape)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(76.dp)
                    .shadow(18.dp, CircleShape, ambientColor = Color(0x66B388FF), spotColor = Color(0x66FF9EC8))
                    .clip(CircleShape)
                    .background(gradient)
                    .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color(0xFF1A0F2E), modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) { index ->
                    Box(
                        Modifier
                            .width(28.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(if (index < step) Color(0xFFFF9EC8) else Color.White.copy(alpha = 0.15f))
                    )
                }
            }
            Text(
                "MAYLOVE  •  PERMISSION GUIDE",
                color = SettingsAccent.copy(alpha = 0.92f), fontSize = 9.sp,
                fontWeight = FontWeight.Bold, letterSpacing = 1.15.sp,
                modifier = Modifier.padding(top = 16.dp), translate = false
            )
            Text(
                stepLabel, color = SettingsMuted, fontSize = 10.sp, letterSpacing = 1.2.sp,
                modifier = Modifier.padding(top = 7.dp), translate = false
            )
            Text(
                title, color = SettingsText, fontSize = 21.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, bottom = 18.dp),
                translate = false
            )
            instructions.forEachIndexed { index, line ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.09f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${index + 1}", color = SettingsAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        line, color = SettingsText, fontSize = 14.sp, lineHeight = 20.sp,
                        modifier = Modifier.weight(1f), translate = false
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.055f))
                    .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Lock, null, tint = SettingsMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    note, color = SettingsMuted, fontSize = 12.sp, lineHeight = 17.sp,
                    modifier = Modifier.weight(1f), translate = false
                )
            }
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x55B388FF), spotColor = Color(0x55FF9EC8))
                    .clip(RoundedCornerShape(16.dp))
                    .background(gradient)
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onConfirm)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(confirm, color = Color(0xFF1A0F2E), fontSize = 15.sp, fontWeight = FontWeight.Bold, translate = false)
            }
            Text(
                dismiss, color = SettingsMuted, fontSize = 14.sp, translate = false,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onDismiss)
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            )
        }
    }
}
