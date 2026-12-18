package com.example.systemcleaner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.systemcleaner.data.NetworkInfo
import com.example.systemcleaner.data.loadNetwork
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.EmptyState
import com.example.systemcleaner.ui.components.GhostButton
import com.example.systemcleaner.ui.components.IconBadge
import com.example.systemcleaner.ui.components.InfoBanner
import com.example.systemcleaner.ui.components.PrimaryButton
import com.example.systemcleaner.ui.components.ScreenHeader
import com.example.systemcleaner.ui.components.SectionLabel
import com.example.systemcleaner.ui.theme.Accent
import com.example.systemcleaner.ui.theme.AmberAccent
import com.example.systemcleaner.ui.theme.BlueAccent
import com.example.systemcleaner.ui.theme.Card
import com.example.systemcleaner.ui.theme.Danger
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SpeedResult(
    val downloadMbps: Double,
    val uploadMbps: Double?,
    val pingMs: Long,
    val jitterMs: Long,
)

private sealed interface SpeedState {
    data object Idle : SpeedState
    data object Testing : SpeedState
    data class Done(val result: SpeedResult) : SpeedState
    data class Failed(val message: String) : SpeedState
}

@Composable
fun NetworkScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var network by remember { mutableStateOf(loadNetwork(context)) }
    var state by remember { mutableStateOf<SpeedState>(SpeedState.Idle) }
    var confirmTest by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<Pair<String, SpeedResult>>() }

    fun startTest() {
        if (state is SpeedState.Testing) return
        network = loadNetwork(context)
        if (!network.connected) {
            state = SpeedState.Failed("Tidak ada koneksi internet")
            return
        }
        state = SpeedState.Testing
        scope.launch {
            val result = withContext(Dispatchers.IO) { runSpeedTest() }
            result.onSuccess { value ->
                state = SpeedState.Done(value)
                val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                history.add(0, time to value)
                while (history.size > 3) history.removeAt(history.size - 1)
            }.onFailure { error ->
                state = SpeedState.Failed(error.message ?: "Tes gagal dijalankan")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 118.dp),
    ) {
        item {
            ScreenHeader(
                title = "Tes Jaringan",
                subtitle = "Ukur kualitas koneksi internet kamu",
                modifier = Modifier.padding(horizontal = 20.dp),
                onBack = onBack,
                trailing = {
                    com.example.systemcleaner.ui.components.TrailingIconButton(
                        Icons.Rounded.Refresh, "Perbarui status"
                    ) { network = loadNetwork(context) }
                },
            )
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Card,
                    border = BorderStroke(1.dp, Stroke),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(9.dp)) {
                            drawCircle(color = if (network.connected) Accent else AmberAccent)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (network.connected) "Terhubung • ${network.transportLabel}" else "Tidak terhubung",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(network.detailLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        IconBadge(icon = Icons.Rounded.NetworkCheck, tint = if (network.connected) Accent else AmberAccent, size = 34.dp, iconSize = 17.dp)
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(14.dp))
                CardSurface(padding = 18.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "KECEPATAN UNDUH",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        SpeedGauge(state = state)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton(
                            text = when (state) {
                                is SpeedState.Testing -> "Menguji jaringan…"
                                is SpeedState.Done -> "Uji ulang"
                                else -> "Mulai tes kecepatan"
                            },
                            icon = Icons.Rounded.Bolt,
                            enabled = state !is SpeedState.Testing && network.connected,
                            onClick = { confirmTest = true },
                        )
                        if (!network.connected) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Tes membutuhkan koneksi internet aktif.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberAccent,
                            )
                        }
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(14.dp))
                val done = state as? SpeedState.Done
                CardSurface(padding = 14.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCell("Unduh", done?.result?.downloadMbps?.let { formatMbps(it) } ?: "—", "Mbps", Modifier.weight(1f))
                        MetricCell("Unggah", done?.result?.uploadMbps?.let { formatMbps(it) } ?: "—", "Mbps", Modifier.weight(1f))
                        MetricCell("Ping", done?.result?.pingMs?.toString() ?: "—", "ms", Modifier.weight(1f))
                        MetricCell("Jitter", done?.result?.jitterMs?.toString() ?: "—", "ms", Modifier.weight(1f))
                    }
                }
            }
        }
        if (state is SpeedState.Failed) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(12.dp))
                    InfoBanner(
                        title = "Tes tidak selesai",
                        text = (state as SpeedState.Failed).message + ". Periksa koneksi lalu coba lagi.",
                        icon = Icons.Rounded.Bolt,
                        tint = Danger,
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                SectionLabel("Riwayat Tes", Modifier.padding(top = 22.dp))
                CardSurface(padding = 16.dp) {
                    if (history.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.NetworkCheck,
                            title = "Belum ada tes",
                            text = "Hasil tes akan muncul di sini setelah pengujian selesai.",
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            history.forEach { (time, result) ->
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    IconBadge(icon = Icons.Rounded.Bolt, tint = Accent, size = 32.dp, iconSize = 16.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            "${formatMbps(result.downloadMbps)} Mbps • Ping ${result.pingMs} ms",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                        )
                                        Text(
                                            "Unggah ${result.uploadMbps?.let { formatMbps(it) } ?: "—"} Mbps • Jitter ${result.jitterMs} ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                    Text(time, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Tes mengunduh sekitar 5 MB dan mengunggah sekitar 1 MB data. Gunakan koneksi yang kuotanya mencukupi.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }
    }

    if (confirmTest) {
        Dialog(onDismissRequest = { confirmTest = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Card,
                border = BorderStroke(1.dp, Stroke),
            ) {
                Column(Modifier.fillMaxWidth().padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(icon = Icons.Rounded.NetworkCheck, tint = BlueAccent, size = 42.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Mulai tes jaringan?", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "Tes akan mengunduh sekitar 5 MB dan mengunggah sekitar 1 MB data melalui koneksi internetmu." +
                            if (network.isMetered) " Koneksi ini terdeteksi bermeter, jadi gunakan kuota secukupnya." else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GhostButton(text = "Batal", onClick = { confirmTest = false }, modifier = Modifier.weight(1f))
                        PrimaryButton(
                            text = "Mulai tes",
                            icon = Icons.Rounded.Bolt,
                            onClick = {
                                confirmTest = false
                                startTest()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedGauge(state: SpeedState) {
    val (label, value, unit, color) = when (state) {
        is SpeedState.Idle -> Quad("SIAP", "—", "tekan mulai", Accent)
        is SpeedState.Testing -> Quad("MENGUJI", "…", "mengukur kecepatan", BlueAccent)
        is SpeedState.Done -> Quad("SELESAI", formatMbps(state.result.downloadMbps), "Mbps", Accent)
        is SpeedState.Failed -> Quad("GAGAL", "—", "coba lagi", Danger)
    }
    val sweep = when (state) {
        is SpeedState.Idle -> 0f
        is SpeedState.Testing -> 220f
        is SpeedState.Done -> 300f
        is SpeedState.Failed -> 90f
    }
    Box(Modifier.size(156.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.width - stroke)
            drawArc(
                color = Color(0xFF1D2C33),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (sweep > 0f) {
                drawArc(
                    color = color,
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            Text(unit, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

private data class Quad(val label: String, val value: String, val unit: String, val color: Color)

@Composable
private fun MetricCell(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        Spacer(Modifier.height(5.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(unit, style = MaterialTheme.typography.labelSmall, color = TextTertiary)
    }
}

private fun formatMbps(value: Double): String = String.format(Locale.US, "%.1f", value)

private fun pingOnce(): Long {
    val start = System.nanoTime()
    val connection = (URL("https://speed.cloudflare.com/__down?bytes=0").openConnection() as HttpURLConnection).apply {
        connectTimeout = 8000
        readTimeout = 8000
        requestMethod = "GET"
    }
    try {
        connection.inputStream.use { it.readBytes() }
    } finally {
        connection.disconnect()
    }
    return (System.nanoTime() - start) / 1_000_000
}

private fun runSpeedTest(): Result<SpeedResult> = runCatching {
    val pings = (1..3).map { pingOnce() }
    val ping = pings.minOrNull() ?: 0L
    val jitter = if (pings.size >= 2) (pings.max() - pings.min()).coerceAtLeast(0L) else 0L

    val downloadMbps = run {
        val connection = (URL("https://speed.cloudflare.com/__down?bytes=5000000").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 20000
            requestMethod = "GET"
        }
        try {
            val start = System.nanoTime()
            var total = 0L
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                }
            }
            val seconds = (System.nanoTime() - start) / 1_000_000_000.0
            if (seconds <= 0.0) 0.0 else (total * 8.0 / 1_000_000.0) / seconds
        } finally {
            connection.disconnect()
        }
    }

    val uploadMbps = runCatching {
        val payload = ByteArray(1024 * 1024)
        val connection = (URL("https://speed.cloudflare.com/__up").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 20000
            requestMethod = "POST"
            doOutput = true
            setFixedLengthStreamingMode(payload.size)
        }
        try {
            val start = System.nanoTime()
            connection.outputStream.use { it.write(payload) }
            connection.inputStream.use { it.readBytes() }
            val seconds = (System.nanoTime() - start) / 1_000_000_000.0
            if (seconds <= 0.0) 0.0 else (payload.size * 8.0 / 1_000_000.0) / seconds
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    SpeedResult(downloadMbps = downloadMbps, uploadMbps = uploadMbps, pingMs = ping, jitterMs = jitter)
}
