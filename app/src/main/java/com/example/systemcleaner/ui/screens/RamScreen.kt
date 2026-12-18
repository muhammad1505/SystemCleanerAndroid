package com.example.systemcleaner.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.loadMemory
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.LinearBar
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary

@Composable
fun RamScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var showDialog by remember { mutableStateOf(false) }
    val memory = remember(tick) { loadMemory(context) }
    val am = remember { context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager }
    val lowRamDevice = remember { am.isLowRamDevice }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Pengoptimal Memori",
                subtitle = "Pantau RAM dan pemakaian memori perangkat",
                modifier = Modifier.padding(horizontal = 20.dp),
                onBack = onBack,
                trailing = {
                    TrailingIconButton(Icons.Rounded.Refresh, "Muat ulang") { tick++ }
                },
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                CardSurface {
                    Column {
                        Text("MEMORI TERSEDIA", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                formatBytes(memory.availBytes),
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "dari ${formatBytes(memory.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        LinearBar(progress = memory.usedFraction, color = BlueAccent, height = 9.dp)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                "${(memory.usedFraction * 100).toInt()}% terpakai",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${formatBytes(memory.availBytes)} tersedia",
                                style = MaterialTheme.typography.labelSmall,
                                color = Accent,
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Rincian Memori", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        MemoryBreakdownRow(
                            label = "Terpakai",
                            value = formatBytes(memory.usedBytes),
                            progress = memory.usedFraction,
                            color = BlueAccent,
                        )
                        Spacer(Modifier.height(16.dp))
                        MemoryBreakdownRow(
                            label = "Tersedia",
                            value = formatBytes(memory.availBytes),
                            progress = 1f - memory.usedFraction,
                            color = Accent,
                        )
                        Spacer(Modifier.height(16.dp))
                        MemoryBreakdownRow(
                            label = "Batas aman sistem",
                            value = if (memory.lowMemory) "Rendah" else "Normal",
                            progress = if (memory.lowMemory) 0.2f else 0.72f,
                            color = if (memory.lowMemory) TextSecondary else Accent,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = "Optimalkan memori",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = {
                        tick++
                        showDialog = true
                    },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (lowRamDevice) "Perangkat ini terdeteksi sebagai perangkat RAM rendah." else "Android mengelola RAM otomatis dan menutup aplikasi yang tidak dipakai saat memori dibutuhkan.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Tips Memori", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        TipRow("Tutup aplikasi yang tidak sedang dipakai.")
                        TipRow("Kurangi widget dan live wallpaper yang berat.")
                        TipRow("Mulai ulang perangkat secara berkala.")
                        TipRow("Hapus cache aplikasi besar dari pengaturan aplikasi.")
                    }
                }
            }
        }
    }

    if (showDialog) {
        Dialog(onDismissRequest = { showDialog = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Card,
                border = BorderStroke(1.dp, Stroke),
            ) {
                Column(Modifier.fillMaxWidth().padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.CheckCircle, tint = Accent, size = 42.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Data memori disegarkan", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                            Text("${formatBytes(memory.availBytes)} memori tersedia", style = MaterialTheme.typography.bodySmall, color = Accent)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "System Cleaner tidak membunuh aplikasi lain secara paksa. Untuk hasil terbaik, tutup aplikasi yang tidak dipakai dan mulai ulang perangkat secara berkala.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Tutup", onClick = { showDialog = false }, icon = null)
                }
            }
        }
    }
}

@Composable
private fun MemoryBreakdownRow(label: String, value: String, progress: Float, color: androidx.compose.ui.graphics.Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        Spacer(Modifier.height(7.dp))
        LinearBar(progress = progress, color = color, height = 5.dp)
    }
}

@Composable
private fun TipRow(text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(9.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
