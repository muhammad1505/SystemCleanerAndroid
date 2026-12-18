package com.example.systemcleaner.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.AppEntry
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.hasUsageAccess
import com.example.systemcleaner.data.loadAppCacheInfo
import com.example.systemcleaner.data.loadApps
import com.example.systemcleaner.data.monogramColors
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.EmptyState
import com.example.systemcleaner.ui.components.GhostButton
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.PrimaryButton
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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun AppsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<AppEntry>?>(null) }
    var cacheByPackage by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var uninstalling by remember { mutableStateOf(false) }
    val pendingUninstall = remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }

    val uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        pendingUninstall.value?.complete(Unit)
    }
    val detailsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        tick++
    }

    LaunchedEffect(tick) {
        val loaded = withContext(Dispatchers.IO) {
            val list = loadApps(context)
            val cache = if (hasUsageAccess(context)) {
                loadAppCacheInfo(context, list).associate { it.packageName to it.cacheBytes }
            } else {
                emptyMap()
            }
            list to cache
        }
        apps = loaded.first
        cacheByPackage = loaded.second
        val available = loaded.first.filter { !it.isSystem }.map { it.packageName }.toSet()
        selected = selected.intersect(available)
    }

    fun isInstalled(packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (_: Exception) {
        false
    }

    fun appInfoIntent(packageName: String): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:$packageName"),
    )

    fun openAppInfo(packageName: String) {
        val intent = appInfoIntent(packageName)
        val launched = runCatching { detailsLauncher.launch(intent) }.isSuccess
        if (!launched) {
            runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    fun openApp(entry: AppEntry) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(entry.packageName)
        val launched = launchIntent?.let { intent ->
            runCatching { context.startActivity(intent) }.isSuccess
        } ?: false
        if (!launched) openAppInfo(entry.packageName)
    }

    fun uninstallCandidates(packageName: String): List<Intent> {
        val uri = Uri.parse("package:$packageName")
        return listOf(
            Intent(Intent.ACTION_DELETE, uri).putExtra(Intent.EXTRA_RETURN_RESULT, true),
            Intent(Intent.ACTION_UNINSTALL_PACKAGE, uri).putExtra(Intent.EXTRA_RETURN_RESULT, true),
        )
    }

    fun startUninstall(packages: List<String>) {
        if (uninstalling) return
        val currentApps = apps.orEmpty()
        val targets = packages.distinct().filter { pkg ->
            val entry = currentApps.firstOrNull { it.packageName == pkg }
            entry != null && !entry.isSystem && isInstalled(pkg)
        }
        if (targets.isEmpty()) {
            feedback = "Tidak ada aplikasi pengguna yang dapat dihapus."
            return
        }
        scope.launch {
            uninstalling = true
            var removed = 0
            var skipped = 0
            var fallbackOpened = false
            try {
                for ((index, pkg) in targets.withIndex()) {
                    val label = currentApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                    feedback = "Menghapus ${index + 1}/${targets.size}: $label"
                    val deferred = CompletableDeferred<Unit>()
                    pendingUninstall.value = deferred
                    var launched = false
                    for (candidate in uninstallCandidates(pkg)) {
                        val ok = runCatching { uninstallLauncher.launch(candidate) }.isSuccess
                        if (ok) {
                            launched = true
                            break
                        }
                    }
                    if (!launched) {
                        pendingUninstall.value = null
                        skipped += targets.size - index
                        if (!fallbackOpened) {
                            fallbackOpened = true
                            openAppInfo(pkg)
                        }
                        break
                    }
                    val returned = withTimeoutOrNull(10 * 60_000L) { deferred.await() } != null
                    pendingUninstall.value = null
                    delay(120)
                    if (!returned) {
                        skipped += targets.size - index
                        if (!fallbackOpened) {
                            fallbackOpened = true
                            openAppInfo(pkg)
                        }
                        break
                    }
                    if (isInstalled(pkg)) {
                        skipped++
                    } else {
                        removed++
                        selected = selected - pkg
                    }
                    tick++
                }
            } finally {
                pendingUninstall.value = null
                uninstalling = false
                if (targets.size > 1 || removed > 0) {
                    selecting = false
                    selected = emptySet()
                }
                feedback = buildString {
                    append("${removed} aplikasi dihapus")
                    if (skipped > 0) append(" • ${skipped} dibatalkan/gagal")
                    if (fallbackOpened) append(" • Setelan aplikasi dibuka untuk penghapusan manual")
                }
                tick++
            }
        }
    }

    val all = apps.orEmpty()
    val filtered = if (query.isBlank()) all else all.filter {
        it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
    }
    val filteredUser = filtered.filter { !it.isSystem }
    val allFilteredSelected = filteredUser.isNotEmpty() && filteredUser.all { it.packageName in selected }
    val userCount = all.count { !it.isSystem }
    val systemCount = all.count { it.isSystem }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (selecting) 232.dp else 118.dp),
        ) {
            item {
                ScreenHeader(
                    title = "Pengelola Aplikasi",
                    subtitle = "Buka, pilih, dan hapus aplikasi terpasang",
                    modifier = Modifier.padding(horizontal = 20.dp),
                    onBack = onBack,
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TrailingIconButton(Icons.Rounded.Refresh, "Muat ulang") {
                                if (!uninstalling) tick++
                            }
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (selecting) Accent else Card,
                                border = BorderStroke(1.dp, if (selecting) Accent else Stroke),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable(enabled = !uninstalling) {
                                        selecting = !selecting
                                        if (!selecting) selected = emptySet()
                                    },
                            ) {
                                Text(
                                    if (selecting) "Selesai" else "Pilih",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selecting) InkDark else TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                )
                            }
                        }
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
                    if (selecting) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !uninstalling && filteredUser.isNotEmpty()) {
                                    selected = if (allFilteredSelected) {
                                        selected - filteredUser.map { it.packageName }.toSet()
                                    } else {
                                        selected + filteredUser.map { it.packageName }.toSet()
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = Card,
                            border = BorderStroke(1.dp, Stroke),
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = allFilteredSelected,
                                    onCheckedChange = null,
                                    enabled = !uninstalling && filteredUser.isNotEmpty(),
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = Accent,
                                        checkmarkColor = InkDark,
                                        uncheckedColor = TextTertiary,
                                    ),
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "Pilih semua (${filteredUser.size} aplikasi pengguna)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        "Aplikasi sistem tidak dapat diuninstal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextTertiary,
                                    )
                                }
                            }
                        }
                    }
                    if (feedback != null) {
                        Spacer(Modifier.height(12.dp))
                        InfoBanner(
                            title = if (uninstalling) "Memproses penghapusan" else "Status pengelola aplikasi",
                            text = feedback.orEmpty(),
                            icon = Icons.Rounded.CheckCircle,
                            tint = if (uninstalling) BlueAccent else Accent,
                        )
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
                        val isSelected = entry.packageName in selected
                        AppRow(
                            entry = entry,
                            selecting = selecting,
                            selected = isSelected,
                            cacheBytes = cacheByPackage[entry.packageName],
                            onClick = {
                                if (selecting) {
                                    if (!entry.isSystem && !uninstalling) {
                                        selected = if (isSelected) {
                                            selected - entry.packageName
                                        } else {
                                            selected + entry.packageName
                                        }
                                    }
                                } else {
                                    openApp(entry)
                                }
                            },
                            onUninstall = if (!selecting && !entry.isSystem) {
                                { startUninstall(listOf(entry.packageName)) }
                            } else {
                                null
                            },
                            onToggleSelect = if (!entry.isSystem) {
                                {
                                    if (!uninstalling) {
                                        selected = if (isSelected) {
                                            selected - entry.packageName
                                        } else {
                                            selected + entry.packageName
                                        }
                                    }
                                }
                            } else {
                                null
                            },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Ketuk aplikasi untuk membukanya. Ikon hapus membuka konfirmasi uninstal sistem Android untuk aplikasi pengguna. Untuk menghapus beberapa sekaligus, tekan Pilih di kanan atas, tandai aplikasi, lalu tekan Hapus.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                    )
                }
            }
        }

        if (selecting) {
            SelectionActionBar(
                selectedCount = selected.size,
                busy = uninstalling,
                onCancel = {
                    if (!uninstalling) {
                        selecting = false
                        selected = emptySet()
                    }
                },
                onDelete = { startUninstall(selected.toList()) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 86.dp),
            )
        }
    }
}

@Composable
private fun SelectionActionBar(
    selectedCount: Int,
    busy: Boolean,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Card,
        border = BorderStroke(1.dp, Stroke),
        shadowElevation = 12.dp,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                if (busy) "Memproses penghapusan…" else "$selectedCount aplikasi dipilih",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Android meminta konfirmasi sistem untuk setiap aplikasi.",
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary,
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(
                    text = "Batal",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    text = if (selectedCount > 0) "Hapus ($selectedCount)" else "Hapus",
                    icon = Icons.Rounded.Delete,
                    enabled = selectedCount > 0 && !busy,
                    onClick = onDelete,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
}

@Composable
private fun AppRow(
    entry: AppEntry,
    selecting: Boolean,
    selected: Boolean,
    cacheBytes: Long?,
    onClick: () -> Unit,
    onUninstall: (() -> Unit)?,
    onToggleSelect: (() -> Unit)?,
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
        border = BorderStroke(1.dp, if (selected) Accent.copy(alpha = 0.55f) else Stroke),
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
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
                val cache = cacheBytes
                if (cache != null && cache > 0) {
                    Spacer(Modifier.height(1.dp))
                    Text(
                        "Cache ${formatBytes(cache)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        maxLines = 1,
                    )
                }
            }
            when {
                selecting && !entry.isSystem && onToggleSelect != null -> {
                    Spacer(Modifier.width(4.dp))
                    Checkbox(
                        checked = selected,
                        onCheckedChange = { onToggleSelect() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = Accent,
                            checkmarkColor = InkDark,
                            uncheckedColor = TextTertiary,
                        ),
                    )
                }
                entry.isSystem -> {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Sistem",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                onUninstall != null -> {
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onUninstall, modifier = Modifier.size(42.dp)) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Uninstal ${entry.label}",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                else -> {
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
}
