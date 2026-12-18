package com.example.systemcleaner.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.formatSignedBytes
import com.example.systemcleaner.data.loadAutoSettings
import com.example.systemcleaner.data.loadLastMaintenance
import com.example.systemcleaner.data.loadMemory
import com.example.systemcleaner.data.recordMaintenance
import com.example.systemcleaner.data.runLocalStorageCleanup
import com.example.systemcleaner.data.saveAutoSettings
import com.example.systemcleaner.data.trimBackgroundProcesses
import com.example.systemcleaner.data.updateMaintenanceSchedule
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.DividerLine
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.LabelValueRow
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.components.TaskProgressDialog
import com.example.systemcleaner.ui.components.TaskResult
import com.example.systemcleaner.ui.components.TaskStatus
import com.example.systemcleaner.ui.components.TaskStep
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.CardHigh
import com.example.systemcleaner.ui.theme.InkDark
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(loadAutoSettings(context)) }
    var record by remember { mutableStateOf(loadLastMaintenance(context)) }
    var showRun by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { updateMaintenanceSchedule(context) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Pengaturan",
                subtitle = "Otomatisasi pembersihan dan optimasi",
                modifier = Modifier.padding(horizontal = 20.dp),
                onBack = onBack,
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Otomatisasi")
                CardSurface {
                    Column {
                        ToggleRow(
                            title = "Pembersih otomatis",
                            subtitle = "Membersihkan cache sementara System Cleaner dan folder kosong di folder yang diizinkan secara berkala.",
                            checked = settings.autoClean,
                            onCheckedChange = { checked ->
                                val next = settings.copy(autoClean = checked)
                                settings = next
                                saveAutoSettings(context, next)
                            },
                        )
                        DividerLine()
                        ToggleRow(
                            title = "Optimasi RAM otomatis",
                            subtitle = "Meminta sistem menghentikan proses latar aplikasi secara berkala.",
                            checked = settings.autoRam,
                            onCheckedChange = { checked ->
                                val next = settings.copy(autoRam = checked)
                                settings = next
                                saveAutoSettings(context, next)
                            },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                InfoBanner(
                    title = "Cakupan otomatisasi",
                    text = "Pembersih otomatis hanya menghapus cache sementara System Cleaner dan folder kosong di folder yang kamu izinkan lewat pemilih folder Android; media dan chat tidak pernah dihapus otomatis. Cache aplikasi lain tidak dapat dihapus langsung oleh aplikasi biasa karena batasan Android. Optimasi RAM meminta sistem menghentikan proses latar aplikasi, dan Android dapat menolak atau menundanya.",
                    icon = Icons.Rounded.Shield,
                    tint = BlueAccent,
                )
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Pemeliharaan Manual", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        PrimaryButton(
                            text = "Jalankan pemeliharaan sekarang",
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = { showRun = true },
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Membersihkan cache sementara System Cleaner, menghapus folder kosong di folder yang diizinkan, dan meminta sistem menghentikan proses latar, lalu mengukur ulang RAM yang tersedia.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary,
                        )
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Hasil Terakhir", Modifier.padding(top = 22.dp))
                CardSurface {
                    Column {
                        val current = record
                        if (current == null) {
                            Text(
                                "Belum ada pemeliharaan yang dijalankan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        } else {
                            LabelValueRow("Waktu", formatRunTime(current.lastRunMs))
                            if (current.cleanRan) {
                                DividerLine()
                                LabelValueRow("Cache dibersihkan", formatBytes(current.cleanedBytes))
                                DividerLine()
                                LabelValueRow("Folder kosong dihapus", "${current.emptyFoldersRemoved} folder")
                            }
                            if (current.ramRan) {
                                DividerLine()
                                LabelValueRow("RAM sebelum", formatBytes(current.ramBefore))
                                DividerLine()
                                LabelValueRow("RAM sesudah", formatBytes(current.ramAfter))
                                DividerLine()
                                val delta = current.ramAfter - current.ramBefore
                                LabelValueRow(
                                    "Perubahan RAM",
                                    formatSignedBytes(delta),
                                    valueColor = when {
                                        delta > 0 -> Accent
                                        delta < 0 -> AmberAccent
                                        else -> TextPrimary
                                    },
                                )
                                DividerLine()
                                LabelValueRow("Permintaan proses latar", "${current.trimmedCount} aplikasi")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Jadwal otomatis memakai WorkManager dan berjalan sekitar tiap 15 menit saat perangkat aktif dengan baterai tidak lemah. Waktu eksekusi dapat ditunda oleh optimasi baterai Android.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
    }

    if (showRun) {
        MaintenanceRunDialog(
            context = context,
            onDismiss = {
                showRun = false
                record = loadLastMaintenance(context)
            },
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = InkDark,
                checkedTrackColor = Accent,
                checkedBorderColor = Accent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = CardHigh,
                uncheckedBorderColor = Stroke,
            ),
        )
    }
}

@Composable
private fun MaintenanceRunDialog(context: Context, onDismiss: () -> Unit) {
    var steps by remember {
        mutableStateOf(
            listOf(
                TaskStep("Membaca status memori"),
                TaskStep("Membersihkan cache & folder kosong"),
                TaskStep("Mengoptimalkan proses latar"),
                TaskStep("Menyimpan hasil & mengukur ulang"),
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
        delay(180)
        setStep(0, TaskStatus.DONE, "${formatBytes(before.availBytes)} tersedia dari ${formatBytes(before.totalBytes)}")
        progress = 0.28f

        setStep(1, TaskStatus.RUNNING)
        val cleanup = withContext(Dispatchers.IO) { runLocalStorageCleanup(context) }
        delay(160)
        setStep(
            1,
            TaskStatus.DONE,
            "${formatBytes(cleanup.cacheBytes)} cache dibersihkan • ${cleanup.emptyFoldersRemoved} folder kosong dihapus" +
                if (cleanup.emptyFoldersFailed > 0) " (${cleanup.emptyFoldersFailed} gagal)" else "",
        )
        progress = 0.54f

        setStep(2, TaskStatus.RUNNING)
        val trim = withContext(Dispatchers.IO) { trimBackgroundProcesses(context) }
        delay(160)
        setStep(2, TaskStatus.DONE, "Permintaan dikirim untuk ${trim.attempted} aplikasi latar")
        progress = 0.78f

        setStep(3, TaskStatus.RUNNING)
        val after = withContext(Dispatchers.IO) { loadMemory(context) }
        recordMaintenance(
            context = context,
            cleanedBytes = cleanup.cacheBytes,
            cleanRan = true,
            ramBefore = before.availBytes,
            ramAfter = after.availBytes,
            ramRan = true,
            trimmedCount = trim.attempted,
            emptyFoldersRemoved = cleanup.emptyFoldersRemoved,
        )
        delay(180)
        val delta = after.availBytes - before.availBytes
        setStep(3, TaskStatus.DONE, "Hasil tersimpan • RAM ${formatBytes(after.availBytes)}")
        progress = 1f

        result = TaskResult(
            title = "Pemeliharaan selesai",
            message = "${formatBytes(after.availBytes)} RAM tersedia",
            lines = listOf(
                "Cache sementara System Cleaner dibersihkan: ${formatBytes(cleanup.cacheBytes)}",
                "Folder kosong dihapus: ${cleanup.emptyFoldersRemoved}" +
                    if (cleanup.emptyFoldersFailed > 0) " (${cleanup.emptyFoldersFailed} gagal dihapus)" else "",
                "RAM tersedia: ${formatBytes(before.availBytes)} → ${formatBytes(after.availBytes)} (${formatSignedBytes(delta)})",
                "Permintaan penghentian proses latar: ${trim.attempted} aplikasi",
                "Android dapat menolak atau menunda penghentian proses latar; angka di atas adalah hasil pengukuran nyata.",
            ),
        )
    }

    TaskProgressDialog(
        title = "Pemeliharaan perangkat",
        subtitle = if (result == null) "Menjalankan proses nyata di perangkat…" else "Selesai",
        steps = steps,
        progress = progress,
        result = result,
        onDismiss = onDismiss,
    )
}

private fun formatRunTime(ms: Long): String = runCatching {
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(ms))
}.getOrDefault("—")
