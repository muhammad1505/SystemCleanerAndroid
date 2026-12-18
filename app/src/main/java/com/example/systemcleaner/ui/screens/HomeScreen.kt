package com.example.systemcleaner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.systemcleaner.data.computeHealth
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.loadBattery
import com.example.systemcleaner.data.loadMemory
import com.example.systemcleaner.data.loadNetwork
import com.example.systemcleaner.data.loadStorage
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.ListRow
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScoreRing
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.StatTile
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.CardHigh
import com.example.systemcleaner.ui.theme.InkDark
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary

@Composable
fun HomeScreen(
    onOpenStorage: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onOpenRam: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenApps: () -> Unit,
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var showScanDialog by remember { mutableStateOf(false) }
    val storage = remember(tick) { loadStorage() }
    val memory = remember(tick) { loadMemory(context) }
    val battery = remember(tick) { loadBattery(context) }
    val network = remember(tick) { loadNetwork(context) }
    val health = remember(tick) { computeHealth(storage, memory, battery, network) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Kesehatan Perangkat",
                subtitle = "Semua yang perlu kamu tahu, dalam satu layar",
                modifier = Modifier.padding(horizontal = 20.dp),
                trailing = {
                    TrailingIconButton(Icons.Rounded.Refresh, "Muat ulang") { tick++ }
                },
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                CardSurface(padding = 18.dp) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "KESEHATAN PERANGKAT",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            IconBadge(icon = Icons.Rounded.Shield, size = 30.dp, iconSize = 15.dp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(health.label, style = MaterialTheme.typography.headlineLarge, color = Accent, fontWeight = FontWeight.ExtraBold)
                                Spacer(Modifier.height(4.dp))
                                Text(health.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(Modifier.width(12.dp))
                            ScoreRing(score = health.score)
                        }
                        Spacer(Modifier.height(18.dp))
                        PrimaryButton("Optimalkan Sekarang", onClick = { showScanDialog = true })
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Ringkasan Cepat", Modifier.padding(top = 22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Penyimpanan",
                        value = formatBytes(storage.freeBytes),
                        caption = "kosong dari ${formatBytes(storage.totalBytes)}",
                        captionColor = Accent,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenStorage,
                    )
                    StatTile(
                        label = "Memori",
                        value = formatBytes(memory.availBytes),
                        caption = "tersedia",
                        captionColor = BlueAccent,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenRam,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Baterai",
                        value = "${battery.percent}%",
                        caption = if (battery.isCharging) "Mengisi daya" else battery.statusLabel,
                        captionColor = if (battery.percent <= 20) AmberAccent else Accent,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenBattery,
                    )
                    StatTile(
                        label = "Jaringan",
                        value = network.transportLabel,
                        caption = if (network.connected) "Terhubung" else "Tidak terhubung",
                        captionColor = if (network.connected) Accent else AmberAccent,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenNetwork,
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Rekomendasi Perangkat", Modifier.padding(top = 22.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ListRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Tinjau file besar",
                        subtitle = "Ada ${formatBytes(storage.usedBytes)} terpakai; lihat kategori penyimpanan.",
                        tint = BlueAccent,
                        onClick = onOpenStorage,
                    )
                    ListRow(
                        icon = Icons.Rounded.Memory,
                        title = "Cek memori perangkat",
                        subtitle = "${formatBytes(memory.usedBytes)} dari ${formatBytes(memory.totalBytes)} memori terpakai.",
                        tint = Accent,
                        onClick = onOpenRam,
                    )
                    ListRow(
                        icon = Icons.Rounded.Chat,
                        title = "Pembersih WhatsApp",
                        subtitle = "Tinjau foto, video, dan audio WhatsApp sebelum menghapus.",
                        tint = Accent,
                        onClick = onOpenWhatsApp,
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Akses Cepat", Modifier.padding(top = 22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAccessCard(
                        icon = Icons.Rounded.PhoneAndroid,
                        title = "Monitor",
                        caption = "${battery.temperatureC.toInt()}°C • ${battery.healthLabel}",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDevice,
                    )
                    QuickAccessCard(
                        icon = Icons.Rounded.Apps,
                        title = "Aplikasi",
                        caption = "Kelola aplikasi terpasang",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenApps,
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    "Skor dihitung dari ruang penyimpanan, memori, baterai, dan koneksi perangkat.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
    }

    if (showScanDialog) {
        ScanResultDialog(
            healthLabel = health.label,
            score = health.score,
            summary = health.summary,
            storageText = "${formatBytes(storage.freeBytes)} ruang kosong dari ${formatBytes(storage.totalBytes)}",
            memoryText = "${formatBytes(memory.availBytes)} memori tersedia",
            batteryText = "Baterai ${battery.percent}% • ${battery.temperatureC.toInt()}°C",
            onDismiss = { showScanDialog = false },
        )
    }
}

@Composable
private fun QuickAccessCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    caption: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Card,
        border = BorderStroke(1.dp, Stroke),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon = icon, tint = Accent, size = 34.dp, iconSize = 17.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text(caption, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 2)
            }
        }
    }
}

@Composable
private fun ScanResultDialog(
    healthLabel: String,
    score: Int,
    summary: String,
    storageText: String,
    memoryText: String,
    batteryText: String,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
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
                        Text("Pemindaian selesai", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text("Skor kesehatan $score • $healthLabel", style = MaterialTheme.typography.bodySmall, color = Accent)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(Modifier.height(14.dp))
                ScanSummaryRow("Penyimpanan", storageText)
                ScanSummaryRow("Memori", memoryText)
                ScanSummaryRow("Baterai", batteryText)
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Tutup", onClick = onDismiss, icon = null)
            }
        }
    }
}

@Composable
private fun ScanSummaryRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.width(84.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
    }
}
