package com.example.systemcleaner.ui.screens

import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.formatDuration
import com.example.systemcleaner.data.loadBattery
import com.example.systemcleaner.data.loadMemory
import com.example.systemcleaner.data.loadStorage
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.DividerLine
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.LabelValueRow
import com.example.systemcleaner.ui.components.ListRow
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.StatTile
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.CardHigh
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.delay

@Composable
fun DeviceScreen(
    onOpenBattery: () -> Unit,
    onOpenApps: () -> Unit,
) {
    val context = LocalContext.current
    var battery by remember { mutableStateOf(loadBattery(context)) }
    var memory by remember { mutableStateOf(loadMemory(context)) }
    val storage = remember { loadStorage() }
    var uptime by remember { mutableStateOf(SystemClock.elapsedRealtime()) }
    val samples = remember { mutableStateListOf<Float>().apply { add(battery.temperatureC) } }

    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            battery = loadBattery(context)
            memory = loadMemory(context)
            uptime = SystemClock.elapsedRealtime()
            samples.add(battery.temperatureC)
            if (samples.size > 24) samples.removeAt(0)
        }
    }

    val tempColor = if (battery.temperatureC >= 40f) AmberAccent else Accent
    val batteryColor = if (battery.percent <= 20) AmberAccent else Accent
    val model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Monitor Perangkat",
                subtitle = "Kondisi langsung perangkat kamu",
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Memori terpakai",
                        value = "${(memory.usedFraction * 100).toInt()}%",
                        caption = "${formatBytes(memory.availBytes)} tersedia",
                        captionColor = BlueAccent,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Baterai",
                        value = "${battery.percent}%",
                        caption = battery.statusLabel,
                        captionColor = batteryColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Suhu baterai",
                        value = "${battery.temperatureC.toInt()}°C",
                        caption = if (battery.temperatureC >= 40f) "Cukup hangat" else "Normal",
                        captionColor = tempColor,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Waktu aktif",
                        value = formatDuration(uptime),
                        caption = "Sejak perangkat menyala",
                        captionColor = TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Aktivitas Langsung", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Suhu baterai", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(
                                    "Diperbarui langsung setiap 2 detik",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(6.dp).background(Accent, RoundedCornerShape(99.dp)))
                                Spacer(Modifier.width(6.dp))
                                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = Accent, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        LiveBarChart(samples = samples)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                "${samples.size} sampel • ${battery.temperatureC.toInt()}°C",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextTertiary,
                                modifier = Modifier.weight(1f),
                            )
                            Text("Skala 20–45°C", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(
                    title = "Kesehatan baterai: ${battery.healthLabel}",
                    text = if (battery.voltageMv > 0) "Tegangan ${battery.voltageMv} mV • ${battery.statusLabel}" else battery.statusLabel,
                    icon = Icons.Rounded.BatteryFull,
                    tint = batteryColor,
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Detail Perangkat", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        LabelValueRow("Perangkat", model)
                        DividerLine()
                        LabelValueRow("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                        DividerLine()
                        LabelValueRow("Memori", formatBytes(memory.totalBytes))
                        DividerLine()
                        LabelValueRow("Penyimpanan", formatBytes(storage.totalBytes))
                        DividerLine()
                        LabelValueRow("Uptime", formatDuration(uptime))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ListRow(
                        icon = Icons.Rounded.BatteryFull,
                        title = "Perawatan Baterai",
                        subtitle = "Lihat kesehatan dan saran pengisian",
                        tint = AmberAccent,
                        onClick = onOpenBattery,
                    )
                    ListRow(
                        icon = Icons.Rounded.Apps,
                        title = "Pengelola Aplikasi",
                        subtitle = "Lihat aplikasi yang terpasang",
                        tint = Accent,
                        onClick = onOpenApps,
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveBarChart(samples: List<Float>) {
    val slots = 24
    Row(
        modifier = Modifier.fillMaxWidth().height(112.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val startIndex = slots - samples.size.coerceAtMost(slots)
        for (i in 0 until slots) {
            val index = i - startIndex
            val value = if (index >= 0 && index < samples.size) samples[index] else null
            val fraction = when {
                value == null -> 0.05f
                else -> ((value - 20f) / 25f).coerceIn(0.08f, 1f)
            }
            val color: Color = when {
                value == null -> CardHigh
                value >= 40f -> AmberAccent
                i % 2 == 0 -> Accent
                else -> BlueAccent
            }
            Box(
                Modifier.weight(1f).fillMaxHeight(fraction).clip(RoundedCornerShape(5.dp)).background(color),
            )
        }
    }
}
