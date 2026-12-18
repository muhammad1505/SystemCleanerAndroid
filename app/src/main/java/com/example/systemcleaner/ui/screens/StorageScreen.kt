package com.example.systemcleaner.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Chat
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.MediaCategory
import com.example.systemcleaner.data.WhatsAppScan
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.hasMediaPermission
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
import kotlinx.coroutines.withContext

@Composable
fun StorageScreen(onOpenWhatsApp: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val storage = remember(tick) { loadStorage() }
    var hasPermission by remember { mutableStateOf(hasMediaPermission(context)) }
    var scan by remember { mutableStateOf<WhatsAppScan?>(null) }
    var loading by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = hasMediaPermission(context)
        tick++
    }

    LaunchedEffect(hasPermission, tick) {
        if (hasPermission) {
            loading = true
            scan = withContext(Dispatchers.IO) { scanAllMedia(context) }
            loading = false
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
                SectionLabel("Alat Pembersih", Modifier.padding(top = 22.dp))
                ListRow(
                    icon = Icons.Rounded.Chat,
                    title = "Pembersih WhatsApp",
                    subtitle = "Tinjau foto, video, dan audio WhatsApp sebelum menghapus.",
                    tint = Accent,
                    onClick = onOpenWhatsApp,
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
