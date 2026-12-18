package com.example.systemcleaner.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.AppCacheInfo
import com.example.systemcleaner.data.CacheAutoClear
import com.example.systemcleaner.data.CacheClearTarget
import com.example.systemcleaner.data.MediaCategory
import com.example.systemcleaner.data.WhatsAppScan
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.hasMediaPermission
import com.example.systemcleaner.data.hasUsageAccess
import com.example.systemcleaner.data.loadAppCacheInfo
import com.example.systemcleaner.data.loadApps
import com.example.systemcleaner.data.loadStorage
import com.example.systemcleaner.data.mediaPermissions
import com.example.systemcleaner.data.scanAllMedia
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.EmptyState
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.LinearBar
import com.example.systemcleaner.ui.components.ListRow
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.SegmentedBar
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AccentDeep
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

@Composable
fun StorageScreen(
    onOpenWhatsApp: () -> Unit,
    onOpenEmptyFolders: () -> Unit = {},
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val storage = remember(tick) { loadStorage() }
    var hasPermission by remember { mutableStateOf(hasMediaPermission(context)) }
    var scan by remember { mutableStateOf<WhatsAppScan?>(null) }
    var loading by remember { mutableStateOf(false) }
    var usageAccess by remember { mutableStateOf(false) }
    var cacheApps by remember { mutableStateOf<List<AppCacheInfo>>(emptyList()) }
    var cacheLoading by remember { mutableStateOf(false) }
    var autoClearEnabled by remember { mutableStateOf(false) }
    var autoServiceConnected by remember { mutableStateOf(false) }
    var autoStatus by remember { mutableStateOf(CacheAutoClear.status) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = hasMediaPermission(context)
        tick++
    }
    val usageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        hasPermission = hasMediaPermission(context)
        tick++
    }
    val detailsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        hasPermission = hasMediaPermission(context)
        tick++
    }
    val accessibilityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        tick++
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            loading = true
            scan = withContext(Dispatchers.IO) { scanAllMedia(context) }
            loading = false
        } else {
            scan = null
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            autoServiceConnected = CacheAutoClear.isConnected()
            val latest = CacheAutoClear.status
            if (latest != autoStatus) {
                autoStatus = latest
                if (!latest.running && latest.total > 0 && latest.processed >= latest.total) {
                    tick++
                }
            }
            delay(250)
        }
    }

    LaunchedEffect(tick) {
        val granted = withContext(Dispatchers.IO) { hasUsageAccess(context) }
        usageAccess = granted
        autoClearEnabled = withContext(Dispatchers.IO) { CacheAutoClear.isServiceEnabled(context) }
        if (granted) {
            cacheLoading = true
            cacheApps = withContext(Dispatchers.IO) {
                loadAppCacheInfo(context, loadApps(context, loadIcons = false))
            }
            cacheLoading = false
        } else {
            cacheApps = emptyList()
            cacheLoading = false
        }
    }

    val mediaTotal = scan?.totalBytes ?: 0L
    val otherUsed = (storage.usedBytes - mediaTotal).coerceAtLeast(0L)
    val freeBytes = storage.freeBytes

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Penyimpanan",
                subtitle = "Lihat ruang terpakai dan kategori media",
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                CardSurface {
                    Column {
                        Text("RUANG TERSEDIA", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            formatBytes(freeBytes),
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "dari ${formatBytes(storage.totalBytes)} • ${formatBytes(storage.usedBytes)} terpakai",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(16.dp))
                        val segments = if (scan != null && mediaTotal > 0) {
                            listOf(
                                mediaTotal.toFloat() to BlueAccent,
                                otherUsed.toFloat() to AmberAccent,
                                freeBytes.toFloat() to Accent,
                            )
                        } else {
                            listOf(
                                storage.usedBytes.toFloat() to BlueAccent,
                                freeBytes.toFloat() to Accent,
                            )
                        }
                        SegmentedBar(segments = segments, height = 9.dp)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            if (scan != null && mediaTotal > 0) {
                                LegendDot("Media", BlueAccent)
                                LegendDot("Sistem", AmberAccent)
                            } else {
                                LegendDot("Terpakai", BlueAccent)
                            }
                            LegendDot("Kosong", Accent)
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Kategori Penyimpanan", Modifier.padding(top = 22.dp))
                CardSurface(padding = 16.dp) {
                    Column {
                        if (loading) {
                            Text("Memindai media di perangkat…", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(12.dp))
                            LinearBar(progress = 0.45f, color = BlueAccent)
                        } else if (!hasPermission) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Izinkan akses media agar System Cleaner bisa menghitung ukuran foto, video, dan audio dengan akurat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                Spacer(Modifier.height(12.dp))
                                PrimaryButton(
                                    text = "Izinkan akses media",
                                    onClick = { permissionLauncher.launch(mediaPermissions()) },
                                    icon = Icons.Rounded.Photo,
                                )
                            }
                        } else if (scan != null) {
                            val categories = scan?.categories.orEmpty()
                            categories.forEach { cat ->
                                CategoryRow(
                                    category = cat,
                                    totalBytes = storage.totalBytes,
                                    icon = categoryIcon(cat.key),
                                    tint = categoryColor(cat.key),
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                            CategoryRow(
                                category = MediaCategory("Sistem & aplikasi", "Sistem & aplikasi", emptyList()),
                                totalBytes = storage.totalBytes,
                                icon = Icons.Rounded.Storage,
                                tint = AmberAccent,
                                overrideBytes = otherUsed,
                                overrideCount = 0,
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Cache Aplikasi", Modifier.padding(top = 22.dp))
                CardSurface(padding = 16.dp) {
                    Column {
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(icon = Icons.Rounded.Storage, tint = BlueAccent, size = 36.dp, iconSize = 18.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Cache aplikasi lain", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Pembacaan ukuran cache aplikasi lain memerlukan Android 8.0+. System Cleaner tetap dapat membersihkan cache miliknya sendiri dan membuka Setelan aplikasi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        } else if (!usageAccess) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(icon = Icons.Rounded.Storage, tint = BlueAccent, size = 36.dp, iconSize = 18.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Ukur cache aplikasi lain", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Android membatasi aplikasi biasa agar tidak menghapus cache aplikasi lain secara langsung. Izinkan Akses Penggunaan untuk melihat ukuran cache tiap aplikasi. Penghapusan langsung memakai layanan aksesibilitas (opsional).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            PrimaryButton(
                                text = "Izinkan akses penggunaan",
                                icon = Icons.Rounded.Settings,
                                onClick = {
                                    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                    val launched = runCatching { usageLauncher.launch(intent) }.isSuccess
                                    if (!launched) {
                                        runCatching { usageLauncher.launch(Intent(Settings.ACTION_SETTINGS)) }
                                    }
                                },
                            )
                        } else {
                            val otherCache = cacheApps
                                .filter { it.packageName != context.packageName }
                                .sumOf { it.cacheBytes }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconBadge(icon = Icons.Rounded.Storage, tint = BlueAccent, size = 36.dp, iconSize = 18.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Cache aplikasi lain", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(formatBytes(otherCache), style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (cacheLoading) {
                                LinearBar(progress = 0.5f, color = BlueAccent)
                                Spacer(Modifier.height(8.dp))
                                Text("Membaca ukuran cache aplikasi…", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            } else {
                                val visible = cacheApps
                                    .filter { it.packageName != context.packageName && it.cacheBytes > 0 }
                                    .take(6)
                                if (visible.isEmpty()) {
                                    Text(
                                        "Tidak ada cache aplikasi lain yang terdeteksi.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                } else {
                                    visible.forEach { info ->
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val intent = Intent(
                                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                        Uri.parse("package:${info.packageName}"),
                                                    )
                                                    val launched = runCatching { detailsLauncher.launch(intent) }.isSuccess
                                                    if (!launched) {
                                                        runCatching {
                                                            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                        }
                                                    }
                                                }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    info.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    if (info.isSystem) "Aplikasi sistem" else info.packageName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextTertiary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(formatBytes(info.cacheBytes), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                val autoTargets = cacheApps
                                    .filter { it.packageName != context.packageName && it.cacheBytes > 0 }
                                    .take(CacheAutoClear.MAX_TARGETS)
                                    .map { CacheClearTarget(it.packageName, it.label) }
                                if (!autoStatus.running && autoStatus.total > 0 && autoStatus.processed > 0) {
                                    Text(
                                        "Pembersihan cache terakhir: ${autoStatus.cleared} berhasil, ${autoStatus.failed} gagal.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                    autoStatus.lastError?.let { reason ->
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            "Alasan terakhir: $reason",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextTertiary,
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                                if (autoStatus.running) {
                                    LinearBar(
                                        progress = if (autoStatus.total > 0) autoStatus.processed.toFloat() / autoStatus.total else 0f,
                                        color = Accent,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Membersihkan cache ${autoStatus.processed + 1}/${autoStatus.total}: ${autoStatus.currentLabel ?: "…"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                } else if (autoTargets.isNotEmpty()) {
                                    val ready = autoClearEnabled && autoServiceConnected
                                    PrimaryButton(
                                        text = when {
                                            !autoClearEnabled -> "Aktifkan hapus cache otomatis"
                                            !autoServiceConnected -> "Layanan belum tersambung – buka Setelan aksesibilitas"
                                            else -> "Hapus cache ${autoTargets.size} aplikasi"
                                        },
                                        icon = if (ready) Icons.Rounded.DeleteSweep else Icons.Rounded.AccessibilityNew,
                                        onClick = {
                                            if (!ready) {
                                                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                                val launched = runCatching { accessibilityLauncher.launch(intent) }.isSuccess
                                                if (!launched) {
                                                    runCatching { accessibilityLauncher.launch(Intent(Settings.ACTION_SETTINGS)) }
                                                }
                                            } else if (CacheAutoClear.start(context, autoTargets)) {
                                                autoStatus = CacheAutoClear.status
                                            }
                                        },
                                    )
                                    Spacer(Modifier.height(8.dp))
                                }
                                Text(
                                    when {
                                        !autoClearEnabled ->
                                            "Ketuk aplikasi untuk membuka Setelan aplikasi. Agar bisa menghapus langsung, aktifkan layanan aksesibilitas \"Hapus cache otomatis\" (System Cleaner). Di Android 13+, APK sideload perlu mengizinkan Setelan terbatas dulu."
                                        !autoServiceConnected ->
                                            "Layanan aksesibilitas terdaftar tetapi belum tersambung. Buka Setelan aksesibilitas, matikan lalu nyalakan lagi layanan \"Hapus cache otomatis\". Jika sakelar tidak bisa diubah, izinkan Setelan terbatas dulu di Setelan aplikasi ini."
                                        else ->
                                            "Tombol di atas membuka Setelan tiap aplikasi lalu menekan Hapus cache lewat layanan aksesibilitas. System Cleaner tidak menghapus cache aplikasi lain secara langsung. Biarkan layar menyala sampai selesai. Label Setelan bisa berbeda antar merek; bila gagal, alasan ditampilkan di atas."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextTertiary,
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Alat Pembersih", Modifier.padding(top = 22.dp))
                ListRow(
                    icon = Icons.Rounded.Chat,
                    title = "Pembersih WhatsApp",
                    subtitle = "Tinjau foto, video, dan audio WhatsApp sebelum menghapus.",
                    tint = Accent,
                    onClick = onOpenWhatsApp,
                )
                Spacer(Modifier.height(10.dp))
                ListRow(
                    icon = Icons.Rounded.FolderOpen,
                    title = "Pembersih Folder Kosong",
                    subtitle = "Pilih folder, lalu hapus subfolder yang kosong",
                    tint = BlueAccent,
                    onClick = onOpenEmptyFolders,
                )
                Spacer(Modifier.height(10.dp))
                InfoBanner(
                    title = "Kendali tetap di tanganmu",
                    text = "System Cleaner tidak menghapus file otomatis. Setiap penghapusan memerlukan persetujuanmu.",
                    icon = Icons.Rounded.FolderOpen,
                    tint = BlueAccent,
                )
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = "Buka pengaturan penyimpanan",
                    icon = Icons.Rounded.Settings,
                    onClick = {
                        val ok = runCatching {
                            context.startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                        }.isSuccess
                        if (!ok) {
                            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS)) }
                        }
                    },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Angka kategori dihitung dari MediaStore perangkat. File privat aplikasi lain tidak dapat diakses.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(color, RoundedCornerShape(99.dp)))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun CategoryRow(
    category: MediaCategory,
    totalBytes: Long,
    icon: ImageVector,
    tint: Color,
    overrideBytes: Long? = null,
    overrideCount: Int? = null,
) {
    val bytes = overrideBytes ?: category.totalBytes
    val count = overrideCount ?: category.count
    val isSystem = overrideBytes != null
    val fraction = if (totalBytes > 0) bytes.toFloat() / totalBytes else 0f
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon = icon, tint = tint, size = 36.dp, iconSize = 18.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    category.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(formatBytes(bytes), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            }
            Spacer(Modifier.height(3.dp))
            Text(
                if (isSystem) "Terpakai di luar media" else "$count file",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
            LinearBar(progress = fraction, color = tint, height = 4.dp)
        }
    }
}

private fun categoryIcon(key: String): ImageVector = when (key) {
    "Foto" -> Icons.Rounded.Photo
    "Video" -> Icons.Rounded.VideoLibrary
    "Audio" -> Icons.Rounded.AudioFile
    "Dokumen" -> Icons.Rounded.Description
    else -> Icons.Rounded.EmojiEmotions
}

private fun categoryColor(key: String): Color = when (key) {
    "Foto" -> BlueAccent
    "Video" -> Accent
    "Audio" -> AmberAccent
    "Dokumen" -> Color(0xFFB58CFF)
    else -> AccentDeep
}
