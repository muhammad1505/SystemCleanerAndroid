package com.example.systemcleaner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0B1220)
private val Panel = Color(0xFF141F30)
private val Panel2 = Color(0xFF1A2940)
private val Mint = Color(0xFF5DE0B5)
private val Muted = Color(0xFF9BAABD)
private val White = Color(0xFFF4F7FB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SystemCleanerApp() }
    }
}

private enum class Screen(val title: String, val icon: ImageVector) {
    HOME("Beranda", Icons.Default.Dashboard),
    STORAGE("Penyimpanan", Icons.Default.Storage),
    WHATSAPP("WhatsApp Cleaner", Icons.Default.Chat),
    RAM("RAM Booster", Icons.Default.Memory),
    NETWORK("Tes Jaringan", Icons.Default.Wifi),
    DEVICE("Monitor Perangkat", Icons.Default.PhoneAndroid),
    APPS("Pengelola Aplikasi", Icons.Default.Apps)
}

@Composable
fun SystemCleanerApp() {
    var selected by remember { mutableStateOf(Screen.HOME) }
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Mint,
            background = Ink,
            surface = Panel,
            onPrimary = Ink,
            onBackground = White,
            onSurface = White
        )
    ) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                NavigationBar(containerColor = Panel) {
                    val items = listOf(Screen.HOME, Screen.STORAGE, Screen.WHATSAPP, Screen.RAM)
                    items.forEach { screen ->
                        NavigationBarItem(
                            selected = selected == screen,
                            onClick = { selected = screen },
                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                            label = { Text(screen.title, fontSize = 10.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Mint,
                                selectedTextColor = Mint,
                                indicatorColor = Panel2,
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                TopBar()
                when (selected) {
                    Screen.HOME -> HomeScreen(onOpen = { selected = it })
                    Screen.STORAGE -> FeatureScreen(
                        "Pembersih Penyimpanan", "Temukan file besar dan media yang ingin ditinjau.",
                        listOf("Foto dan video", "File unduhan", "File berukuran besar", "File sementara yang dapat diakses"),
                        "Pindai penyimpanan"
                    )
                    Screen.WHATSAPP -> FeatureScreen(
                        "WhatsApp Cleaner", "Tinjau media WhatsApp yang tersedia. Pilih sendiri sebelum menghapus.",
                        listOf("Foto", "Video", "Voice note", "Dokumen", "Stiker dan GIF"),
                        "Pindai media WhatsApp"
                    )
                    Screen.RAM -> FeatureScreen(
                        "RAM Booster", "Pantau penggunaan memori. Android mengelola RAM secara otomatis.",
                        listOf("Penggunaan RAM", "Memori tersedia", "Aplikasi yang berjalan", "Tips menghemat memori"),
                        "Perbarui informasi RAM"
                    )
                    Screen.NETWORK -> FeatureScreen(
                        "Tes Jaringan", "Ukur kualitas koneksi. Tes kecepatan dapat memakai kuota internet.",
                        listOf("Download", "Upload", "Ping", "Jitter", "Riwayat pengujian"),
                        "Mulai tes jaringan"
                    )
                    Screen.DEVICE -> FeatureScreen(
                        "Monitor Perangkat", "Ringkasan kondisi perangkat berdasarkan data yang diizinkan Android.",
                        listOf("Informasi perangkat", "Baterai", "Suhu (jika tersedia)", "Waktu aktif"),
                        "Perbarui monitor"
                    )
                    Screen.APPS -> FeatureScreen(
                        "Pengelola Aplikasi", "Lihat aplikasi terpasang dan buka halaman info sistem Android.",
                        listOf("Daftar aplikasi", "Ukuran aplikasi", "Info aplikasi", "Uninstall melalui konfirmasi Android"),
                        "Muat daftar aplikasi"
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(38.dp).background(Mint, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.CleaningServices, null, tint = Ink)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("SYSTEM CLEANER", color = White, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("Ringan • Rapi • Terkontrol", color = Muted, fontSize = 11.sp)
        }
        Icon(Icons.Default.Settings, contentDescription = "Pengaturan", tint = Muted)
    }
}

@Composable
private fun HomeScreen(onOpen: (Screen) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Perangkat kamu", color = Muted, fontSize = 13.sp)
                Text("Semua terlihat lebih teratur.", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Ringkasan penyimpanan", color = Muted, fontSize = 12.sp)
                            Text("Siap diperiksa", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(Modifier.size(54.dp).background(Panel2, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.DonutLarge, null, tint = Mint, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { 0.42f },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = Mint,
                        trackColor = Panel2
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Contoh tampilan — data aktual akan ditampilkan setelah izin dan pemindaian.", color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("Alat utama", color = White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FeatureRow("Pembersih Penyimpanan", "Tinjau file dan media", Icons.Default.Storage) { onOpen(Screen.STORAGE) }
                FeatureRow("WhatsApp Cleaner", "Foto, video, audio, dokumen", Icons.Default.Chat) { onOpen(Screen.WHATSAPP) }
                FeatureRow("RAM Booster", "Pantau penggunaan memori", Icons.Default.Memory) { onOpen(Screen.RAM) }
                FeatureRow("Tes Jaringan", "Download, upload, ping", Icons.Default.Wifi) { onOpen(Screen.NETWORK) }
                FeatureRow("Monitor Perangkat", "Baterai dan informasi sistem", Icons.Default.PhoneAndroid) { onOpen(Screen.DEVICE) }
                FeatureRow("Pengelola Aplikasi", "Daftar dan info aplikasi", Icons.Default.Apps) { onOpen(Screen.APPS) }
            }
        }
        item {
            Text("Privasi utama", color = Mint, fontWeight = FontWeight.SemiBold)
            Text("Tidak ada file yang dihapus otomatis. Setiap tindakan penghapusan harus ditinjau dan dikonfirmasi pengguna.", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FeatureRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).background(Panel2, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Mint)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Muted, fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = Muted)
    }
}

@Composable
private fun FeatureScreen(title: String, description: String, rows: List<String>, action: String) {
    var message by remember(title) { mutableStateOf("Belum ada pemindaian. Tekan tombol untuk memulai alur fitur.") }
    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(title, color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(description, color = Muted, fontSize = 13.sp)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Modul fitur", color = Mint, fontWeight = FontWeight.SemiBold)
                    rows.forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircleOutline, null, tint = Mint, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(row, color = White, fontSize = 14.sp)
                        }
                        HorizontalDivider(color = Panel2)
                    }
                }
            }
        }
        item {
            Button(
                onClick = { message = "Kerangka UI siap. Integrasi API dan izin Android untuk modul ini perlu dilengkapi." },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Mint, contentColor = Ink),
                shape = RoundedCornerShape(14.dp)
            ) { Text(action, fontWeight = FontWeight.Bold) }
        }
        item {
            Text(message, color = Muted, fontSize = 12.sp)
        }
    }
}
