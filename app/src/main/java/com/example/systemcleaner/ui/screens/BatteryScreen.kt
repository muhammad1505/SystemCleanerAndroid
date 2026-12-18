package com.example.systemcleaner.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.loadBattery
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.CheckTipRow
import com.example.systemcleaner.ui.components.LinearBar
import com.example.systemcleaner.ui.components.ListRow
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary

@Composable
fun BatteryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val battery = remember(tick) { loadBattery(context) }
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val powerSave = remember(tick) { powerManager.isPowerSaveMode }
    val tempFraction = ((battery.temperatureC - 20f) / 25f).coerceIn(0.05f, 1f)
    val tempColor = if (battery.temperatureC >= 40f) AmberAccent else BlueAccent
    val healthProgress = if (battery.healthLabel == "Baik") 0.92f else 0.45f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Perawatan Baterai",
                subtitle = "Pantau kesehatan dan daya perangkat kamu",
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
                        Text("TINGKAT PENGISIAN", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                "${battery.percent}%",
                                style = MaterialTheme.typography.displaySmall,
                                color = Accent,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.height(0.dp))
                            Text(
                                battery.statusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(start = 10.dp, bottom = 6.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        LinearBar(progress = battery.percent / 100f, color = if (battery.percent <= 20) AmberAccent else Accent, height = 9.dp)
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Kinerja", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Suhu baterai", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text("${battery.temperatureC.toInt()}°C", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        Spacer(Modifier.height(7.dp))
                        LinearBar(progress = tempFraction, color = tempColor, height = 5.dp)
                        Spacer(Modifier.height(18.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Kesehatan baterai", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(battery.healthLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                        Spacer(Modifier.height(7.dp))
                        LinearBar(progress = healthProgress, color = Accent, height = 5.dp)
                        Spacer(Modifier.height(18.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Tegangan", style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text(if (battery.voltageMv > 0) "${battery.voltageMv} mV" else "—", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Mode Daya", Modifier.padding(top = 22.dp))
                ListRow(
                    icon = Icons.Rounded.Bolt,
                    title = "Hemat daya",
                    subtitle = if (powerSave) "Aktif • ketuk untuk mengelola" else "Nonaktif • ketuk untuk mengaktifkan",
                    tint = if (powerSave) Accent else BlueAccent,
                    trailingText = if (powerSave) "Aktif" else "Nonaktif",
                    trailingColor = if (powerSave) Accent else TextSecondary,
                    onClick = {
                        val ok = runCatching {
                            context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
                        }.isSuccess
                        if (!ok) runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                    },
                )
                Spacer(Modifier.height(10.dp))
                ListRow(
                    icon = Icons.Rounded.Settings,
                    title = "Pengaturan baterai",
                    subtitle = "Buka pengaturan baterai Android",
                    tint = AmberAccent,
                    onClick = {
                        val ok = runCatching {
                            context.startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
                        }.isSuccess
                        if (!ok) runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                    },
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Jaga Kesehatan Baterai", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        CheckTipRow("Hindari suhu panas berlebih saat mengisi daya.")
                        CheckTipRow("Jaga level baterai di rentang 20–80% bila memungkinkan.")
                        CheckTipRow("Gunakan charger dan kabel yang sesuai standar.")
                        CheckTipRow("Hindari penggunaan berat saat perangkat sedang mengisi.")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Informasi baterai berasal dari sensor dan API sistem Android. Perangkat ${Build.MANUFACTURER} ${Build.MODEL} dapat menyediakan data yang berbeda.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
    }
}
