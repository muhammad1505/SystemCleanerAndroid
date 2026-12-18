package com.example.systemcleaner.ui.screens

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.MediaCategory
import com.example.systemcleaner.data.MediaItem
import com.example.systemcleaner.data.MediaThumbnails
import com.example.systemcleaner.data.WhatsAppScan
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.hasMediaPermission
import com.example.systemcleaner.data.mediaPermissions
import com.example.systemcleaner.data.scanWhatsAppMedia
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.EmptyState
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.LinearBar
import com.example.systemcleaner.ui.components.PillsRow
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AccentDeep
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.CardHigh
import com.example.systemcleaner.ui.theme.InkDark
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WhatsAppScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var hasPermission by remember { mutableStateOf(hasMediaPermission(context)) }
    var scan by remember { mutableStateOf<WhatsAppScan?>(null) }
    var loading by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    var filter by remember { mutableStateOf("Semua") }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = hasMediaPermission(context)
        tick++
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedIds = emptySet()
            tick++
        }
    }

    LaunchedEffect(hasPermission, tick) {
        if (hasPermission) {
            loading = true
            scan = withContext(Dispatchers.IO) { scanWhatsAppMedia(context) }
            loading = false
        }
    }

    BackHandler(enabled = reviewing) { reviewing = false }

    if (reviewing) {
        val currentScan = scan
        val filtered = currentScan?.items.orEmpty().filter { filter == "Semua" || it.category == filter }
        val allFilteredSelected = filtered.isNotEmpty() && filtered.all { it.id in selectedIds }
        val selectedItems = currentScan?.items.orEmpty().filter { it.id in selectedIds }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 130.dp),
        ) {
            item {
                ScreenHeader(
                    title = "Pilih Media",
                    subtitle = "${selectedIds.size} media dipilih • ${formatBytes(selectedItems.sumOf { it.sizeBytes })}",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    onBack = { reviewing = false },
                    trailing = {
                        TrailingIconButton(Icons.Rounded.Refresh, "Pindai ulang") { tick++ }
                    },
                )
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    PillsRow(
                        options = listOf("Semua", "Foto", "Video", "Audio", "Dokumen", "Stiker"),
                        selected = filter,
                        onSelect = { filter = it },
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            selectedIds = if (allFilteredSelected) {
                                selectedIds - filtered.map { it.id }.toSet()
                            } else {
                                selectedIds + filtered.map { it.id }.toSet()
                            }
                        }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = allFilteredSelected,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = Accent,
                                checkmarkColor = InkDark,
                                uncheckedColor = TextTertiary,
                            ),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (allFilteredSelected) "Batalkan pilihan" else "Pilih semua (${filtered.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                        )
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Photo,
                        title = "Tidak ada media",
                        text = "Belum ada media WhatsApp pada kategori ini.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    MediaSelectRow(
                        item = item,
                        selected = item.id in selectedIds,
                        onToggle = {
                            selectedIds = if (item.id in selectedIds) selectedIds - item.id else selectedIds + item.id
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(12.dp))
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                        PrimaryButton(
                            text = if (selectedIds.isEmpty()) "Pilih media untuk dihapus" else "Hapus ${selectedIds.size} media terpilih",
                            icon = Icons.Rounded.Delete,
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                if (selectedItems.isNotEmpty()) {
                                    runCatching {
                                        val pending = MediaStore.createDeleteRequest(
                                            context.contentResolver,
                                            selectedItems.map { it.uri },
                                        )
                                        deleteLauncher.launch(
                                            IntentSenderRequest.Builder(pending.intentSender).build()
                                        )
                                    }
                                }
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Android akan menampilkan dialog konfirmasi sebelum file dihapus.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                        )
                    } else {
                        InfoBanner(
                            title = "Butuh Android 11+",
                            text = "Penghapusan massal dengan dialog sistem tersedia di Android 11 ke atas. Kamu tetap dapat meninjau ukuran dan pratinjau media di sini.",
                            icon = Icons.Rounded.Delete,
                            tint = AmberAccent,
                        )
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Pembersih WhatsApp",
                subtitle = "Tinjau media WhatsApp sebelum dihapus",
                modifier = Modifier.padding(horizontal = 20.dp),
                onBack = onBack,
                trailing = {
                    if (hasPermission) {
                        TrailingIconButton(Icons.Rounded.Refresh, "Pindai ulang") { tick++ }
                    }
                },
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                CardSurface {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("MEDIA WHATSAPP", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    when {
                                        !hasPermission -> "Butuh izin"
                                        loading -> "Memindai…"
                                        scan != null -> formatBytes(scan?.totalBytes ?: 0L)
                                        else -> "—"
                                    },
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Spacer(Modifier.height(4.dp))
                                val sub = when {
                                    !hasPermission -> "Izinkan akses media untuk melihat ukuran media WhatsApp."
                                    loading -> "Menghitung media di perangkat…"
                                    scan != null -> "${scan?.totalCount ?: 0} file ditemukan"
                                    else -> "Belum dipindai"
                                }
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = Accent)
                            }
                            Spacer(Modifier.width(12.dp))
                            IconBadge(icon = Icons.Rounded.Chat, tint = Accent, size = 52.dp, iconSize = 26.dp)
                        }
                        Spacer(Modifier.height(16.dp))
                        if (!hasPermission) {
                            PrimaryButton(
                                text = "Izinkan akses media",
                                icon = Icons.Rounded.Photo,
                                onClick = { permissionLauncher.launch(mediaPermissions()) },
                            )
                        } else if (loading) {
                            LinearBar(progress = 0.5f, color = Accent)
                        } else {
                            PrimaryButton(
                                text = "Tinjau & bersihkan",
                                icon = Icons.Rounded.Delete,
                                onClick = {
                                    filter = "Semua"
                                    reviewing = true
                                },
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Kategori Media", Modifier.padding(top = 22.dp))
                if (!hasPermission) {
                    InfoBanner(
                        title = "Privasi terjaga",
                        text = "System Cleaner hanya membaca metadata media yang diizinkan. Database chat WhatsApp tidak pernah diakses.",
                        icon = Icons.Rounded.Chat,
                        tint = BlueAccent,
                    )
                } else if (loading && scan == null) {
                    CardSurface {
                        Text("Memindai media WhatsApp…", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                } else if (scan != null && (scan?.totalCount ?: 0) == 0) {
                    CardSurface {
                        EmptyState(
                            icon = Icons.Rounded.Chat,
                            title = "Belum ada media WhatsApp",
                            text = "Foto, video, audio, dokumen, dan stiker WhatsApp yang terlihat akan muncul di sini.",
                        )
                    }
                } else {
                    val categories = scan?.categories.orEmpty()
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        categories.forEach { cat ->
                            MediaCategoryRow(
                                category = cat,
                                onClick = {
                                    filter = cat.key
                                    reviewing = true
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Pratinjau dimuat langsung di perangkat. Penghapusan selalu melalui konfirmasi sistem Android dan file yang dihapus tidak dapat dikembalikan.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
    }
}

@Composable
private fun MediaCategoryRow(
    category: MediaCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Card,
        border = BorderStroke(1.dp, Stroke),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val first = category.items.firstOrNull()
            if (first != null) {
                MediaThumb(context = context, item = first, size = 52.dp)
            } else {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(13.dp)).background(CardHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        mediaIcon(category.key),
                        contentDescription = null,
                        tint = mediaTint(category.key),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(category.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text("${category.count} file", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Text(formatBytes(category.totalBytes), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun MediaSelectRow(
    item: MediaItem,
    selected: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val dateText = remember(item.id, item.dateModified) {
        if (item.dateModified > 0) {
            runCatching {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(item.dateModified * 1000L))
            }.getOrNull()
        } else {
            null
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onToggle),
        shape = RoundedCornerShape(18.dp),
        color = Card,
        border = BorderStroke(1.dp, if (selected) Accent.copy(alpha = 0.55f) else Stroke),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MediaThumb(context = context, item = item, size = 56.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "${item.category} • ${formatBytes(item.sizeBytes)}" + if (dateText != null) " • $dateText" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Accent,
                    checkmarkColor = InkDark,
                    uncheckedColor = TextTertiary,
                ),
            )
        }
    }
}

@Composable
private fun rememberMediaThumb(context: Context, item: MediaItem): Bitmap? {
    var thumb by remember(item.uri) { mutableStateOf(MediaThumbnails.cached(item)) }
    LaunchedEffect(item.uri) {
        if (thumb == null) {
            thumb = withContext(Dispatchers.IO) { MediaThumbnails.load(context, item) }
        }
    }
    return thumb
}

@Composable
private fun MediaThumb(context: Context, item: MediaItem, size: Dp, modifier: Modifier = Modifier) {
    val thumb = rememberMediaThumb(context, item)
    Box(
        modifier = modifier.size(size).clip(RoundedCornerShape(13.dp)).background(CardHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb.asImageBitmap(),
                contentDescription = "Pratinjau ${item.name}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                mediaIcon(item.category),
                contentDescription = null,
                tint = mediaTint(item.category),
                modifier = Modifier.size(size * 0.42f),
            )
        }
    }
}

private fun mediaIcon(key: String): ImageVector = when (key) {
    "Foto" -> Icons.Rounded.Photo
    "Video" -> Icons.Rounded.VideoLibrary
    "Audio" -> Icons.Rounded.AudioFile
    "Dokumen" -> Icons.Rounded.Description
    else -> Icons.Rounded.EmojiEmotions
}

private fun mediaTint(key: String): Color = when (key) {
    "Foto" -> BlueAccent
    "Video" -> Accent
    "Audio" -> AmberAccent
    "Dokumen" -> Color(0xFFB58CFF)
    else -> AccentDeep
}
