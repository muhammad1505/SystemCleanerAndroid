package com.example.systemcleaner.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.BatteryInfo
import com.example.systemcleaner.data.CacheAutoClear
import com.example.systemcleaner.data.CacheClearTarget
import com.example.systemcleaner.data.HealthSnapshot
import com.example.systemcleaner.data.MemoryInfo
import com.example.systemcleaner.data.NetworkInfo
import com.example.systemcleaner.data.StorageInfo
import com.example.systemcleaner.data.computeHealth
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.formatSignedBytes
import com.example.systemcleaner.data.hasUsageAccess
import com.example.systemcleaner.data.loadAppCacheInfo
import com.example.systemcleaner.data.loadApps
import com.example.systemcleaner.data.loadBattery
import com.example.systemcleaner.data.loadMemory
import com.example.systemcleaner.data.loadNetwork
import com.example.systemcleaner.data.loadStorage
import com.example.systemcleaner.data.runLocalStorageCleanup
import com.example.systemcleaner.data.trimBackgroundProcesses
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.ListRow
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScoreRing
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.StatTile
import com.example.systemcleaner.ui.components.TaskProgressDialog
import com.example.systemcleaner.ui.components.TaskResult
import com.example.systemcleaner.ui.components.TaskStatus
import com.example.systemcleaner.ui.components.TaskStep
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun HomeScreen(
    onOpenStorage: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onOpenRam: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenDevice: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var showOptimize by remember { mutableStateOf(false) }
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TrailingIconButton(Icons.Rounded.Refresh, "Muat ulang") { tick++ }
                        TrailingIconButton(Icons.Rounded.Settings, "Pengaturan") { onOpenSettings() }
                    }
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
                        PrimaryButton("Optimalkan Sekarang", onClick = { showOptimize = true })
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

    if (showOptimize) {
        OptimizeFlowDialog(
            context = context,
            onDismiss = {
                showOptimize = false
                tick++
            },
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

private data class DeviceSnapshot(
    val storage: StorageInfo,
    val memory: MemoryInfo,
    val battery: BatteryInfo,
    val network: NetworkInfo,
    val health: HealthSnapshot,
)

private suspend fun readDeviceSnapshot(context: Context): DeviceSnapshot = withContext(Dispatchers.IO) {
    val storage = loadStorage()
    val memory = loadMemory(context)
    val battery = loadBattery(context)
    val network = loadNetwork(context)
    DeviceSnapshot(
        storage = storage,
        memory = memory,
        battery = battery,
        network = network,
        health = computeHealth(storage, memory, battery, network),
    )
}

@Composable
private fun OptimizeFlowDialog(context: Context, onDismiss: () -> Unit) {
    var steps by remember {
        mutableStateOf(
            listOf(
                TaskStep("Memeriksa kondisi perangkat"),
                TaskStep("Membersihkan cache & folder kosong"),
                TaskStep("Membersihkan cache aplikasi lain"),
                TaskStep("Mengoptimalkan proses latar"),
                TaskStep("Menghitung ulang kesehatan"),
            )
        )
    }
    var progress by remember { mutableFloatStateOf(0f) }
    var result by remember { mutableStateOf<TaskResult?>(null) }

    fun setStep(index: Int, status: TaskStatus, detail: String? = null) {
        steps = steps.mapIndexed { i, step ->
            if (i == index) step.copy(status = status, detail = detail) else step
        }
    }

    LaunchedEffect(Unit) {
        setStep(0, TaskStatus.RUNNING)
        progress = 0.08f
        val before = readDeviceSnapshot(context)
        delay(220)
        setStep(
            0,
            TaskStatus.DONE,
            "Penyimpanan ${formatBytes(before.storage.freeBytes)} kosong • RAM ${formatBytes(before.memory.availBytes)} tersedia",
        )
        progress = 0.24f

        setStep(1, TaskStatus.RUNNING)
        val cleanup = withContext(Dispatchers.IO) { runLocalStorageCleanup(context) }
        delay(200)
        val folderDetail = when {
            cleanup.emptyFoldersRemoved > 0 && cleanup.emptyFoldersFailed > 0 ->
                "${cleanup.emptyFoldersRemoved} folder kosong dihapus, ${cleanup.emptyFoldersFailed} gagal"
            cleanup.emptyFoldersRemoved > 0 ->
                "${cleanup.emptyFoldersRemoved} folder kosong dihapus"
            cleanup.emptyFoldersFailed > 0 ->
                "${cleanup.emptyFoldersFailed} folder kosong gagal dihapus"
            else ->
                "belum ada folder kosong di folder yang diizinkan"
        }
        setStep(
            1,
            TaskStatus.DONE,
            "${formatBytes(cleanup.cacheBytes)} cache dibersihkan • $folderDetail",
        )
        progress = 0.42f

        setStep(2, TaskStatus.RUNNING)
        progress = 0.46f
        val usageGranted = withContext(Dispatchers.IO) { hasUsageAccess(context) }
        val cacheInfos = if (usageGranted) {
            withContext(Dispatchers.IO) {
                loadAppCacheInfo(context, loadApps(context, loadIcons = false))
                    .filter { it.packageName != context.packageName }
            }
        } else {
            emptyList()
        }
        val otherAppCache = if (usageGranted) cacheInfos.sumOf { it.cacheBytes } else null
        val autoClearEnabled = CacheAutoClear.isServiceEnabled(context)
        val autoServiceConnected = CacheAutoClear.isConnected()
        val autoTargets = if (autoClearEnabled && autoServiceConnected) {
            cacheInfos
                .filter { it.cacheBytes > 0 }
                .take(CacheAutoClear.MAX_TARGETS)
                .map { CacheClearTarget(it.packageName, it.label) }
        } else {
            emptyList()
        }
        var autoStarted = false
        var autoCleared = 0
        var autoFailed = 0
        var autoTimedOut = false
        if (autoTargets.isNotEmpty() && CacheAutoClear.start(context, autoTargets)) {
            autoStarted = true
            val timeoutMs = 15_000L * autoTargets.size + 10_000L
            val finalStatus = withTimeoutOrNull(timeoutMs) {
                while (CacheAutoClear.status.running) delay(300)
                CacheAutoClear.status
            }
            if (finalStatus == null) {
                autoTimedOut = true
                CacheAutoClear.cancel()
            } else {
                autoCleared = finalStatus.cleared
                autoFailed = finalStatus.failed
            }
        }
        val autoDetail = when {
            autoTimedOut -> "dibatalkan karena waktu habis"
            autoStarted -> "$autoCleared aplikasi dibersihkan, $autoFailed gagal"
            !usageGranted -> "butuh izin Akses Penggunaan"
            !autoClearEnabled -> "layanan aksesibilitas belum aktif"
            !autoServiceConnected -> "layanan aksesibilitas belum tersambung"
            autoTargets.isEmpty() -> "tidak ada cache aplikasi lain"
            else -> "pembersihan otomatis tidak dapat dimulai"
        }
        setStep(2, TaskStatus.DONE, autoDetail)
        progress = 0.62f

        setStep(3, TaskStatus.RUNNING)
        progress = 0.66f
        val trim = withContext(Dispatchers.IO) { trimBackgroundProcesses(context) }
        delay(180)
        setStep(3, TaskStatus.DONE, "Permintaan dikirim untuk ${trim.attempted} aplikasi latar")
        progress = 0.8f

        setStep(4, TaskStatus.RUNNING)
        progress = 0.86f
        val after = readDeviceSnapshot(context)
        delay(180)
        val scoreDelta = after.health.score - before.health.score
        val scoreDeltaText = when {
            scoreDelta > 0 -> " (+$scoreDelta)"
            scoreDelta < 0 -> " ($scoreDelta)"
            else -> ""
        }
        setStep(4, TaskStatus.DONE, "Skor ${before.health.score} → ${after.health.score}$scoreDeltaText")
        progress = 1f

        val storageDelta = after.storage.freeBytes - before.storage.freeBytes
        val memoryDelta = after.memory.availBytes - before.memory.availBytes
        val otherCacheLabel = otherAppCache?.let { formatBytes(it) }
        result = TaskResult(
            title = "Optimasi selesai",
            message = "Skor kesehatan ${after.health.score} • ${after.health.label}",
            lines = listOfNotNull(
                "Cache sementara System Cleaner dibersihkan: ${formatBytes(cleanup.cacheBytes)}",
                "Folder kosong dihapus: ${cleanup.emptyFoldersRemoved}" +
                    if (cleanup.emptyFoldersFailed > 0) " (${cleanup.emptyFoldersFailed} gagal dihapus)" else "",
                when {
                    autoTimedOut -> "Pembersihan cache aplikasi lain dibatalkan karena waktu habis."
                    autoStarted && (autoCleared > 0 || autoFailed > 0) ->
                        "Cache aplikasi lain dibersihkan lewat Setelan: $autoCleared berhasil, $autoFailed gagal."
                    !usageGranted ->
                        "Cache aplikasi lain: perlu Android 8.0+ dan izin Akses Penggunaan untuk melihat ukurannya."
                    !autoClearEnabled && (otherAppCache ?: 0L) > 0L ->
                        "Cache aplikasi lain terdeteksi: ${otherCacheLabel ?: "0 B"}. Aktifkan layanan aksesibilitas \"Hapus cache otomatis\" di Penyimpanan agar bisa dibersihkan langsung, atau bersihkan dari Setelan aplikasi."
                    autoClearEnabled && !autoServiceConnected && (otherAppCache ?: 0L) > 0L ->
                        "Layanan aksesibilitas belum tersambung. Buka Setelan aksesibilitas, lalu matikan dan nyalakan lagi layanan \"Hapus cache otomatis\"."
                    autoStarted -> "Cache aplikasi lain tidak perlu dibersihkan."
                    else -> null
                },
                "Ruang kosong: ${formatBytes(before.storage.freeBytes)} → ${formatBytes(after.storage.freeBytes)} (${formatSignedBytes(storageDelta)})",
                "RAM tersedia: ${formatBytes(before.memory.availBytes)} → ${formatBytes(after.memory.availBytes)} (${formatSignedBytes(memoryDelta)})",
                "Permintaan penghentian proses latar: ${trim.attempted} aplikasi",
                "Skor kesehatan: ${before.health.score} → ${after.health.score}",
                "Android dapat menolak atau menunda penghentian proses latar; angka di atas adalah hasil pengukuran nyata.",
            ),
            actionLabel = "Buka setelan cache aplikasi",
        )
    }

    TaskProgressDialog(
        title = "Mengoptimalkan perangkat",
        subtitle = if (result == null) "Menjalankan pemeliharaan nyata…" else "Selesai",
        steps = steps,
        progress = progress,
        result = result,
        onDismiss = onDismiss,
        onResultAction = {
            val opened = runCatching {
                context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
            }.isSuccess
            if (!opened) {
                runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        },
    )
}
