package com.example.systemcleaner.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.AppEntry
import com.example.systemcleaner.data.loadApps
import com.example.systemcleaner.data.monogramColors
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.EmptyState
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.InkDark
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    val uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { tick++ }

    fun openApp(entry: AppEntry) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(entry.packageName)
        val launched = launchIntent?.let { intent ->
            runCatching { context.startActivity(intent) }.isSuccess
        } ?: false
        if (!launched) {
            val infoIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${entry.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(infoIntent) }
        }
    }

    fun uninstallApp(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${entry.packageName}"))
        runCatching { uninstallLauncher.launch(intent) }
    }

    LaunchedEffect(tick) {
        apps = withContext(Dispatchers.IO) { loadApps(context) }
    }

    val all = apps.orEmpty()
    val filtered = if (query.isBlank()) all else all.filter {
        it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
    }
    val userCount = all.count { !it.isSystem }
    val systemCount = all.count { it.isSystem }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Pengelola Aplikasi",
                subtitle = "Lihat dan kelola aplikasi yang terpasang",
                modifier = Modifier.padding(horizontal = 20.dp),
                onBack = onBack,
                trailing = {
                    TrailingIconButton(Icons.Rounded.Refresh, "Muat ulang") { tick++ }
                },
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                CardSurface(padding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.Apps, tint = Accent, size = 42.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (apps == null) "Memuat aplikasi…" else "${all.size} aplikasi terpasang",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (apps == null) "Membaca daftar dari sistem" else "$userCount aplikasi pengguna • $systemCount aplikasi sistem",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Card,
                    border = BorderStroke(1.dp, Stroke),
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text("Cari aplikasi", style = MaterialTheme.typography.bodyMedium, color = TextTertiary)
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                cursorBrush = SolidColor(Accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
        item {
            SectionLabel(
                if (query.isBlank()) "Semua Aplikasi" else "Hasil Pencarian (${filtered.size})",
                Modifier.padding(horizontal = 20.dp).padding(top = 20.dp),
            )
        }
        when {
            apps == null -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Accent, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                    }
                }
            }
            filtered.isEmpty() -> {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Search,
                        title = "Aplikasi tidak ditemukan",
                        text = "Coba kata kunci lain atau periksa ejaan nama aplikasi.",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
            else -> {
                items(filtered, key = { it.packageName }) { entry ->
                    AppRow(
                        entry = entry,
                        onOpen = { openApp(entry) },
                        onUninstall = if (entry.isSystem) null else ({ uninstallApp(entry) }),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(12.dp))
                Text(
                    "Ketuk aplikasi untuk langsung membukanya. Ikon hapus membuka konfirmasi uninstal sistem Android (khusus aplikasi pengguna); aplikasi sistem tidak dapat diuninstal.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    entry: AppEntry,
    onOpen: () -> Unit,
    onUninstall: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = when (monogramColors(entry.packageName)) {
        0 -> Accent
        1 -> BlueAccent
        else -> AmberAccent
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Card,
        border = BorderStroke(1.dp, Stroke),
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val icon = entry.icon
            if (icon != null) {
                Image(
                    bitmap = icon.asImageBitmap(),
                    contentDescription = "Ikon ${entry.label}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)),
                )
            } else {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(palette.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        entry.label.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    entry.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (entry.isSystem) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "Sistem",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            } else if (onUninstall != null) {
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onUninstall, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Uninstal ${entry.label}",
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = TextTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
