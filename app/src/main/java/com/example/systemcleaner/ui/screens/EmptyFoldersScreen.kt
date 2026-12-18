package com.example.systemcleaner.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.systemcleaner.data.FolderScanResult
import com.example.systemcleaner.data.GrantedFolder
import com.example.systemcleaner.data.deleteEmptyFolders
import com.example.systemcleaner.data.grantedCleanupFolders
import com.example.systemcleaner.data.queryFolderName
import com.example.systemcleaner.data.releaseCleanupFolderPermission
import com.example.systemcleaner.data.releaseOtherCleanupFolders
import com.example.systemcleaner.data.scanEmptyFolders
import com.example.systemcleaner.data.takeCleanupFolderPermission
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.GhostButton
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.LinearBar
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EmptyFoldersScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf<GrantedFolder?>(null) }
    var scan by remember { mutableStateOf<FolderScanResult?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                takeCleanupFolderPermission(context, uri)
            }.onSuccess {
                releaseOtherCleanupFolders(context, uri)
                folder = GrantedFolder(uri = uri, name = queryFolderName(context, uri))
                scan = null
                feedback = null
                tick++
            }.onFailure {
                feedback = "Izin folder tidak dapat disimpan. Coba pilih folder lain."
            }
        }
    }

    LaunchedEffect(Unit) {
        val existing = withContext(Dispatchers.IO) {
            grantedCleanupFolders(context).firstOrNull()
        }
        if (folder == null) folder = existing
        loaded = true
    }

    LaunchedEffect(folder?.uri, tick) {
        val current = folder
        if (current == null) {
            scan = null
            scanning = false
            return@LaunchedEffect
        }
        scanning = true
        scan = withContext(Dispatchers.IO) { scanEmptyFolders(context, current.uri) }
        scanning = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Folder Kosong",
                subtitle = "Hapus subfolder kosong di folder yang kamu pilih",
                modifier = Modifier.padding(horizontal = 20.dp),
                onBack = onBack,
                trailing = {
                    if (folder != null) {
                        TrailingIconButton(Icons.Rounded.Refresh, "Periksa ulang") {
                            if (!deleting && !scanning) tick++
                        }
                    }
                },
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                when {
                    !loaded -> {
                        CardSurface(padding = 24.dp) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Accent, strokeWidth = 3.dp, modifier = Modifier.size(26.dp))
                            }
                        }
                    }
                    folder == null -> {
                        CardSurface(padding = 18.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconBadge(icon = Icons.Rounded.FolderOpen, tint = BlueAccent, size = 52.dp, iconSize = 26.dp)
                                Spacer(Modifier.height(12.dp))
                                Text("Belum ada folder dipilih", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Pilih satu folder lewat pemilih folder Android. System Cleaner hanya akan memeriksa dan menghapus subfolder kosong di dalam folder tersebut.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                Spacer(Modifier.height(16.dp))
                                PrimaryButton(
                                    text = "Pilih folder",
                                    icon = Icons.Rounded.FolderOpen,
                                    onClick = { picker.launch(null) },
                                )
                            }
                        }
                    }
                    else -> {
                        val currentFolder = folder
                        if (currentFolder != null) {
                            val result = scan
                            CardSurface(padding = 18.dp) {
                                Column {
                                    Text("FOLDER TERPILIH", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconBadge(icon = Icons.Rounded.FolderOpen, tint = BlueAccent, size = 38.dp, iconSize = 19.dp)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            currentFolder.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    if (scanning || deleting) {
                                        LinearBar(progress = 0.5f, color = BlueAccent)
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            if (deleting) "Menghapus folder kosong…" else "Memeriksa folder…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    } else if (result != null) {
                                        Row(verticalAlignment = Alignment.Bottom) {
                                            Text(
                                                result.emptyFolderCount.toString(),
                                                style = MaterialTheme.typography.headlineLarge,
                                                color = Accent,
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                "folder kosong",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                modifier = Modifier.padding(bottom = 6.dp),
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        if (result.emptyFolderCount == 0) {
                                            Text(
                                                if (result.failedReads > 0) {
                                                    "Sebagian folder tidak dapat dibaca (izin mungkin dicabut)."
                                                } else {
                                                    "Tidak ada subfolder kosong di folder ini."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (result.failedReads > 0) AmberAccent else TextSecondary,
                                            )
                                        } else if (result.samplePaths.isNotEmpty()) {
                                            Text(
                                                "Contoh: " + result.samplePaths.joinToString(", "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextTertiary,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (result.failedReads > 0 && result.emptyFolderCount > 0) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                "${result.failedReads} bagian tidak dapat dibaca dan tidak akan dihapus.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberAccent,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            PrimaryButton(
                                text = when {
                                    deleting -> "Menghapus…"
                                    scan != null -> "Hapus ${scan?.emptyFolderCount ?: 0} folder kosong"
                                    else -> "Periksa folder"
                                },
                                icon = Icons.Rounded.Delete,
                                enabled = !scanning && !deleting && (scan?.emptyFolderCount ?: 0) > 0,
                                onClick = { confirmDelete = true },
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GhostButton(
                                    text = "Ganti folder",
                                    icon = Icons.Rounded.FolderOpen,
                                    onClick = { if (!deleting && !scanning) picker.launch(null) },
                                    modifier = Modifier.weight(1f),
                                )
                                GhostButton(
                                    text = "Lepas akses",
                                    onClick = {
                                        if (!deleting && !scanning) {
                                            releaseCleanupFolderPermission(context, currentFolder.uri)
                                            releaseOtherCleanupFolders(context, null)
                                            folder = null
                                            scan = null
                                            feedback = "Akses folder dilepas."
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
        if (feedback != null) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(14.dp))
                    InfoBanner(
                        title = "Status folder kosong",
                        text = feedback.orEmpty(),
                        icon = Icons.Rounded.FolderOpen,
                        tint = if (feedback.orEmpty().contains("tidak", ignoreCase = true) || feedback.orEmpty().contains("gagal", ignoreCase = true)) AmberAccent else Accent,
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Cara Kerja", Modifier.padding(top = 22.dp))
                CardSurface(padding = 16.dp) {
                    Column {
                        Text(
                            "System Cleaner memakai izin folder dari pemilih dokumen Android (SAF). Hanya subfolder yang benar-benar kosong yang dihapus; file dan folder yang berisi tidak disentuh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Folder yang kamu pilih juga dipakai saat menjalankan Optimalkan Sekarang dan pemeliharaan otomatis yang aktif.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                        )
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        val count = scan?.emptyFolderCount ?: 0
        val folderName = folder?.name.orEmpty()
        Dialog(onDismissRequest = { if (!deleting) confirmDelete = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Card,
                border = BorderStroke(1.dp, Stroke),
            ) {
                Column(Modifier.fillMaxWidth().padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.Delete, tint = AmberAccent, size = 42.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Hapus folder kosong?", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "$count folder kosong di \"$folderName\" akan dihapus permanen. File dan folder yang berisi tidak disentuh.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton(
                            text = "Batal",
                            onClick = { confirmDelete = false },
                            modifier = Modifier.weight(1f),
                        )
                        PrimaryButton(
                            text = "Hapus",
                            icon = Icons.Rounded.Delete,
                            onClick = {
                                confirmDelete = false
                                val current = folder
                                if (current != null) {
                                    scope.launch {
                                        deleting = true
                                        val outcome = withContext(Dispatchers.IO) {
                                            deleteEmptyFolders(context, current.uri)
                                        }
                                        deleting = false
                                        val parts = mutableListOf<String>()
                                        if (outcome.removed > 0) parts += "${outcome.removed} folder kosong dihapus"
                                        if (outcome.failed > 0) parts += "${outcome.failed} gagal dihapus"
                                        feedback = parts.joinToString(" • ").ifBlank { "Tidak ada folder kosong yang dihapus." }
                                        tick++
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}
