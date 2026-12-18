package com.example.systemcleaner.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.formatSignedBytes
import com.example.systemcleaner.data.loadMemory
import com.example.systemcleaner.data.runLocalStorageCleanup
import com.example.systemcleaner.data.trimBackgroundProcesses
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.LinearBar
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.TaskProgressDialog
import com.example.systemcleaner.ui.components.TaskResult
import com.example.systemcleaner.ui.components.TaskStatus
import com.example.systemcleaner.ui.components.TaskStep
import com.example.systemcleaner.ui.components.TrailingIconButton
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun RamScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var showOptimize by remember { mutableStateOf(false) }
    val memory = remember(tick) { loadMemory(context) }
    val lowRamDevice = remember {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).isLowRamDevice
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Pengoptimal Memori",
                subtitle = "Pantau RAM dan pemakaian memori perangkat",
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
                        Text("MEMORI TERSEDIA", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                formatBytes(memory.availBytes),
                                style = MaterialTheme.typography.displaySmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "dari ${formatBytes(memory.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 5.dp),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        LinearBar(progress = memory.usedFraction, color = BlueAccent, height = 9.dp)
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                "${(memory.usedFraction * 100).toInt()}% terpakai",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${formatBytes(memory.availBytes)} tersedia",
                                style = MaterialTheme.typography.labelSmall,
                                color = Accent,
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Rincian Memori", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        MemoryBreakdownRow(
                            label = "Terpakai",
                            value = formatBytes(memory.usedBytes),
                            progress = memory.usedFraction,
                            color = BlueAccent,
                        )
                        Spacer(Modifier.height(16.dp))
                        MemoryBreakdownRow(
                            label = "Tersedia",
                            value = formatBytes(memory.availBytes),
                            progress = 1f - memory.usedFraction,
                            color = Accent,
                        )
                        Spacer(Modifier.height(16.dp))
                        MemoryBreakdownRow(
                            label = "Batas aman sistem",
                            value = if (memory.lowMemory) "Rendah" else "Normal",
                            progress = if (memory.lowMemory) 0.2f else 0.72f,
                            color = if (memory.lowMemory) TextSecondary else Accent,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton(
                    text = "Optimalkan memori",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = { showOptimize = true },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (lowRamDevice) {
                        "Perangkat ini terdeteksi sebagai perangkat RAM rendah. Optimasi membersihkan cache System Cleaner dan folder kosong yang diizinkan, lalu meminta sistem menghentikan proses latar aplikasi pengguna."
                    } else {
                        "Optimasi membersihkan cache System Cleaner dan folder kosong yang diizinkan, mengirim permintaan ke sistem untuk menghentikan proses latar, lalu mengukur ulang RAM yang benar-benar tersedia."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Tips Memori", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        TipRow("Tutup aplikasi yang tidak sedang dipakai.")
                        TipRow("Kurangi widget dan live wallpaper yang berat.")
                        TipRow("Mulai ulang perangkat secara berkala.")
                        TipRow("Hapus cache aplikasi besar dari pengaturan aplikasi.")
                    }
                }
            }
        }
    }

    if (showOptimize) {
        MemoryOptimizeDialog(
            context = context,
            onDismiss = {
                showOptimize = false
                tick++
            },
        )
    }
}

@Composable
private fun MemoryOptimizeDialog(context: Context, onDismiss: () -> Unit) {
    var steps by remember {
        mutableStateOf(
            listOf(
                TaskStep("Membaca status memori"),
                TaskStep("Menghentikan proses latar"),
                TaskStep("Membersihkan cache & folder kosong"),
                TaskStep("Mengukur ulang memori"),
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
        val before = withContext(Dispatchers.IO) { loadMemory(context) }
        delay(200)
        setStep(
            0,
            TaskStatus.DONE,
            "${formatBytes(before.availBytes)} tersedia dari ${formatBytes(before.totalBytes)}",
        )
        progress = 0.3f

        setStep(1, TaskStatus.RUNNING)
        val trim = withContext(Dispatchers.IO) { trimBackgroundProcesses(context) }
        delay(160)
        setStep(1, TaskStatus.DONE, "Permintaan dikirim untuk ${trim.attempted} aplikasi latar")
        progress = 0.56f

        setStep(2, TaskStatus.RUNNING)
        val cleanup = withContext(Dispatchers.IO) { runLocalStorageCleanup(context) }
        delay(160)
        setStep(
            2,
            TaskStatus.DONE,
            "${formatBytes(cleanup.cacheBytes)} cache dibersihkan • ${cleanup.emptyFoldersRemoved} folder kosong dihapus" +
                if (cleanup.emptyFoldersFailed > 0) " (${cleanup.emptyFoldersFailed} gagal)" else "",
        )
        progress = 0.78f

        setStep(3, TaskStatus.RUNNING)
        val after = withContext(Dispatchers.IO) { loadMemory(context) }
        delay(180)
        val delta = after.availBytes - before.availBytes
        setStep(3, TaskStatus.DONE, "${formatBytes(after.availBytes)} tersedia (${formatSignedBytes(delta)})")
        progress = 1f

        result = TaskResult(
            title = "Optimasi memori selesai",
            message = "${formatBytes(after.availBytes)} RAM tersedia",
            lines = listOf(
                "RAM tersedia: ${formatBytes(before.availBytes)} → ${formatBytes(after.availBytes)} (${formatSignedBytes(delta)})",
                "Permintaan penghentian proses latar: ${trim.attempted} aplikasi",
                "Cache sementara System Cleaner dibersihkan: ${formatBytes(cleanup.cacheBytes)}",
                "Folder kosong dihapus: ${cleanup.emptyFoldersRemoved}" +
                    if (cleanup.emptyFoldersFailed > 0) " (${cleanup.emptyFoldersFailed} gagal dihapus)" else "",
                "Android dapat menolak atau menunda penghentian proses latar. Angka di atas adalah hasil pengukuran ulang, bukan estimasi.",
            ),
        )
    }

    TaskProgressDialog(
        title = "Mengoptimalkan memori",
        subtitle = if (result == null) "Memproses aplikasi latar dan mengukur ulang RAM…" else "Selesai",
        steps = steps,
        progress = progress,
        result = result,
        onDismiss = onDismiss,
    )
}

@Composable
private fun MemoryBreakdownRow(label: String, value: String, progress: Float, color: Color) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
        }
        Spacer(Modifier.height(7.dp))
        LinearBar(progress = progress, color = color, height = 5.dp)
    }
}

@Composable
private fun TipRow(text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Accent, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(9.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}
