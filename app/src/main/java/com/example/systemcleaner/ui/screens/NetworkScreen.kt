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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.window.Dialog
import com.example.systemcleaner.data.formatBytes
import com.example.systemcleaner.data.loadNetwork
import com.example.systemcleaner.ui.components.CardSurface
import com.example.systemcleaner.ui.components.EmptyState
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
import com.example.systemcleaner.ui.theme.Danger
import com.example.systemcleaner.ui.theme.Stroke
import com.example.systemcleaner.ui.theme.TextPrimary
import com.example.systemcleaner.ui.theme.TextSecondary
import com.example.systemcleaner.ui.theme.TextTertiary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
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

private data class SpeedProgress(
    val phaseTitle: String,
    val detail: String,
    val progress: Float,
    val liveMbps: Double? = null,
    val livePingMs: Long? = null,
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
    val liveFlow = remember {
        MutableStateFlow(SpeedProgress("Siap", "Tekan mulai untuk menguji koneksi", 0f))
    }
    val live by liveFlow.collectAsState()

    fun startTest() {
        if (state is SpeedState.Testing) return
        network = loadNetwork(context)
        if (!network.connected) {
            state = SpeedState.Failed("Tidak ada koneksi internet")
            return
        }
        liveFlow.value = SpeedProgress("Menyiapkan tes", "Menghubungi server pengukuran…", 0.01f)
        state = SpeedState.Testing
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runSpeedTest { progress -> liveFlow.value = progress }
            }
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

    val testing = state is SpeedState.Testing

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
                    TrailingIconButton(Icons.Rounded.Refresh, "Perbarui status") {
                        network = loadNetwork(context)
                    }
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
                        IconBadge(
                            icon = Icons.Rounded.NetworkCheck,
                            tint = if (network.connected) Accent else AmberAccent,
                            size = 34.dp,
                            iconSize = 17.dp,
                        )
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
                        SpeedGauge(state = state, live = live)
                        if (testing) {
                            Spacer(Modifier.height(10.dp))
                            Column(Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        live.phaseTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        "${(live.progress.coerceIn(0f, 1f) * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Accent,
                                    )
                                }
                                Spacer(Modifier.height(7.dp))
                                LinearBar(progress = live.progress, color = BlueAccent, height = 7.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    live.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    live.livePingMs?.let { ping ->
                                        Text(
                                            "Ping $ping ms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BlueAccent,
                                        )
                                    }
                                    live.liveMbps?.let { speed ->
                                        Text(
                                            "Kecepatan ${formatMbps(speed)} Mbps",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Accent,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton(
                            text = when (state) {
                                is SpeedState.Testing -> "Menguji jaringan… ${(live.progress.coerceIn(0f, 1f) * 100).toInt()}%"
                                is SpeedState.Done -> "Uji ulang"
                                else -> "Mulai tes kecepatan"
                            },
                            icon = Icons.Rounded.Bolt,
                            enabled = !testing && network.connected,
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
                val downloadingLive = testing && live.phaseTitle.contains("unduh", ignoreCase = true)
                val uploadingLive = testing && live.phaseTitle.contains("unggah", ignoreCase = true)
                CardSurface(padding = 14.dp) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCell(
                            label = "Unduh",
                            value = when {
                                done != null -> done.result.downloadMbps.let(::formatMbps)
                                downloadingLive -> live.liveMbps?.let(::formatMbps) ?: "…"
                                testing -> "—"
                                else -> "—"
                            },
                            unit = "Mbps",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCell(
                            label = "Unggah",
                            value = when {
                                done != null -> done.result.uploadMbps?.let(::formatMbps) ?: "—"
                                uploadingLive -> live.liveMbps?.let(::formatMbps) ?: "…"
                                else -> "—"
                            },
                            unit = "Mbps",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCell(
                            label = "Ping",
                            value = when {
                                done != null -> done.result.pingMs.toString()
                                testing -> live.livePingMs?.toString() ?: "…"
                                else -> "—"
                            },
                            unit = "ms",
                            modifier = Modifier.weight(1f),
                        )
                        MetricCell(
                            label = "Jitter",
                            value = done?.result?.jitterMs?.toString() ?: "—",
                            unit = "ms",
                            modifier = Modifier.weight(1f),
                        )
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
private fun SpeedGauge(state: SpeedState, live: SpeedProgress) {
    val testing = state is SpeedState.Testing
    val pingPhase = testing && live.phaseTitle.contains("ping", ignoreCase = true)
    val uploadPhase = testing && live.phaseTitle.contains("unggah", ignoreCase = true)
    val label = when {
        state is SpeedState.Idle -> "SIAP"
        testing -> when {
            pingPhase -> "PING"
            uploadPhase -> "UNGGAH"
            else -> "UNDUH"
        }
        state is SpeedState.Done -> "SELESAI"
        else -> "GAGAL"
    }
    val value = when {
        state is SpeedState.Idle -> "—"
        testing -> when {
            pingPhase -> live.livePingMs?.toString() ?: "…"
            else -> live.liveMbps?.let(::formatMbps) ?: "…"
        }
        state is SpeedState.Done -> formatMbps(state.result.downloadMbps)
        else -> "—"
    }
    val unit = when {
        state is SpeedState.Idle -> "tekan mulai"
        testing -> if (pingPhase) "ms" else "Mbps"
        state is SpeedState.Done -> "Mbps"
        else -> "coba lagi"
    }
    val color = when {
        state is SpeedState.Failed -> Danger
        pingPhase -> BlueAccent
        uploadPhase -> BlueAccent
        testing -> Accent
        else -> Accent
    }
    val sweep = when {
        state is SpeedState.Idle -> 0f
        testing -> (270f * live.progress.coerceIn(0f, 1f)).coerceAtLeast(18f)
        state is SpeedState.Done -> 300f
        else -> 70f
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
        useCaches = false
    }
    try {
        connection.inputStream.use { it.readBytes() }
    } finally {
        connection.disconnect()
    }
    return (System.nanoTime() - start) / 1_000_000
}

private fun runSpeedTest(onProgress: (SpeedProgress) -> Unit): Result<SpeedResult> = runCatching {
    onProgress(SpeedProgress("Mengukur ping", "Mengirim 3 paket uji ke server…", 0.02f))
    val pings = mutableListOf<Long>()
    for (i in 1..3) {
        val ms = pingOnce()
        pings += ms
        onProgress(
            SpeedProgress(
                phaseTitle = "Mengukur ping",
                detail = "Percobaan $i dari 3 selesai: $ms ms",
                progress = 0.15f * (i / 3f),
                livePingMs = pings.minOrNull(),
            )
        )
    }
    val ping = pings.minOrNull() ?: 0L
    val jitter = if (pings.size >= 2) (pings.max() - pings.min()).coerceAtLeast(0L) else 0L

    val expectedDownload = 5_000_000L
    onProgress(
        SpeedProgress(
            phaseTitle = "Menguji kecepatan unduh",
            detail = "Mengunduh 5 MB dari server…",
            progress = 0.16f,
            livePingMs = ping,
        )
    )
    val downloadMbps = run {
        val connection = (URL("https://speed.cloudflare.com/__down?bytes=$expectedDownload").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 25000
            requestMethod = "GET"
            useCaches = false
        }
        try {
            val start = System.nanoTime()
            var total = 0L
            var lastEmit = 0L
            connection.inputStream.use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    val elapsedMs = (System.nanoTime() - start) / 1_000_000
                    if (elapsedMs - lastEmit >= 100 || total >= expectedDownload) {
                        lastEmit = elapsedMs
                        val seconds = elapsedMs / 1000.0
                        val liveMbps = if (seconds > 0.001) (total * 8.0 / 1_000_000.0) / seconds else 0.0
                        val fraction = (total.toFloat() / expectedDownload).coerceIn(0f, 1f)
                        onProgress(
                            SpeedProgress(
                                phaseTitle = "Menguji kecepatan unduh",
                                detail = "${formatBytes(total)} dari ${formatBytes(expectedDownload)} terunduh",
                                progress = 0.15f + 0.55f * fraction,
                                liveMbps = liveMbps,
                                livePingMs = ping,
                            )
                        )
                    }
                }
            }
            val seconds = (System.nanoTime() - start) / 1_000_000_000.0
            if (seconds <= 0.0) 0.0 else (total * 8.0 / 1_000_000.0) / seconds
        } finally {
            connection.disconnect()
        }
    }
    onProgress(
        SpeedProgress(
            phaseTitle = "Unduh selesai",
            detail = "${formatMbps(downloadMbps)} Mbps • ${formatBytes(expectedDownload)} data",
            progress = 0.70f,
            liveMbps = downloadMbps,
            livePingMs = ping,
        )
    )

    val payloadSize = 1_000_000
    val uploadMbps = runCatching {
        val payload = ByteArray(payloadSize)
        val connection = (URL("https://speed.cloudflare.com/__up").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 25000
            requestMethod = "POST"
            doOutput = true
            useCaches = false
            setFixedLengthStreamingMode(payloadSize)
            setRequestProperty("Content-Type", "application/octet-stream")
        }
        try {
            var sent = 0
            var lastEmit = 0L
            val start = System.nanoTime()
            connection.outputStream.use { output ->
                while (sent < payloadSize) {
                    val chunk = minOf(16 * 1024, payloadSize - sent)
                    output.write(payload, sent, chunk)
                    sent += chunk
                    val elapsedMs = (System.nanoTime() - start) / 1_000_000
                    if (elapsedMs - lastEmit >= 100 || sent >= payloadSize) {
                        lastEmit = elapsedMs
                        val seconds = elapsedMs / 1000.0
                        val liveMbps = if (seconds > 0.001) (sent * 8.0 / 1_000_000.0) / seconds else 0.0
                        val fraction = sent.toFloat() / payloadSize
                        onProgress(
                            SpeedProgress(
                                phaseTitle = "Menguji kecepatan unggah",
                                detail = "${formatBytes(sent.toLong())} dari ${formatBytes(payloadSize.toLong())} terkirim",
                                progress = 0.70f + 0.30f * fraction,
                                liveMbps = liveMbps,
                                livePingMs = ping,
                            )
                        )
                    }
                }
                output.flush()
            }
            val seconds = (System.nanoTime() - start) / 1_000_000_000.0
            connection.inputStream.use { it.readBytes() }
            if (seconds <= 0.0) 0.0 else (payloadSize * 8.0 / 1_000_000.0) / seconds
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    onProgress(
        SpeedProgress(
            phaseTitle = "Selesai",
            detail = "Tes selesai • Ping $ping ms",
            progress = 1f,
            liveMbps = uploadMbps ?: downloadMbps,
            livePingMs = ping,
        )
    )
    SpeedResult(downloadMbps = downloadMbps, uploadMbps = uploadMbps, pingMs = ping, jitterMs = jitter)
}
