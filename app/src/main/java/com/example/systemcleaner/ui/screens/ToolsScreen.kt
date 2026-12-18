package com.example.systemcleaner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.ListRow
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary

@Composable
fun ToolsScreen(
    onOpenWhatsApp: () -> Unit,
    onOpenRam: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Perkakas & Privasi",
                subtitle = "Alat perawatan perangkat dan kontrol privasi",
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Peralatan")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ListRow(
                        icon = Icons.Rounded.Chat,
                        title = "Pembersih WhatsApp",
                        subtitle = "Tinjau foto, video, audio, dan stiker",
                        tint = Accent,
                        onClick = onOpenWhatsApp,
                    )
                    ListRow(
                        icon = Icons.Rounded.Memory,
                        title = "Pengoptimal Memori",
                        subtitle = "Pantau RAM tersedia dan pemakaian memori",
                        tint = BlueAccent,
                        onClick = onOpenRam,
                    )
                    ListRow(
                        icon = Icons.Rounded.Wifi,
                        title = "Tes Jaringan",
                        subtitle = "Ukur kecepatan unduh, latensi, dan jitter",
                        tint = BlueAccent,
                        onClick = onOpenNetwork,
                    )
                    ListRow(
                        icon = Icons.Rounded.PhoneAndroid,
                        title = "Monitor Perangkat",
                        subtitle = "Suhu baterai, uptime, dan detail perangkat",
                        tint = Accent,
                        onClick = onOpenDevice,
                    )
                    ListRow(
                        icon = Icons.Rounded.BatteryFull,
                        title = "Perawatan Baterai",
                        subtitle = "Kesehatan baterai dan saran pengisian",
                        tint = AmberAccent,
                        onClick = onOpenBattery,
                    )
                    ListRow(
                        icon = Icons.Rounded.Apps,
                        title = "Pengelola Aplikasi",
                        subtitle = "Buka, pilih, dan hapus aplikasi terpasang",
                        tint = Accent,
                        onClick = onOpenApps,
                    )
                    ListRow(
                        icon = Icons.Rounded.Settings,
                        title = "Pengaturan Otomatis",
                        subtitle = "Pembersih dan optimasi RAM terjadwal",
                        tint = BlueAccent,
                        onClick = onOpenSettings,
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Perlindungan", Modifier.padding(top = 22.dp))
                InfoBanner(
                    title = "Semua diproses lokal",
                    text = "Pemindaian penyimpanan, memori, dan baterai dilakukan di perangkatmu. Tidak ada data yang diunggah ke server.",
                    icon = Icons.Rounded.Security,
                    tint = Accent,
                )
                Spacer(Modifier.height(12.dp))
                InfoBanner(
                    title = "Privasi media",
                    text = "Akses media hanya diminta saat kamu membuka fitur pembersih media, dan dapat dicabut kapan saja dari Pengaturan Android.",
                    icon = Icons.Rounded.Chat,
                    tint = BlueAccent,
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(16.dp))
                Text(
                    "System Cleaner tidak mengubah database atau chat aplikasi lain.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
    }
}
