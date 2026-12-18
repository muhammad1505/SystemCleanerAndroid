package com.example.systemcleaner.data

import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import java.util.Locale
import java.util.Random
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToLong

data class SpeedTestProgress(
    val phaseTitle: String,
    val detail: String,
    val progress: Float,
    val liveMbps: Double? = null,
    val livePingMs: Long? = null,
)

data class SpeedTestResult(
    val downloadMbps: Double,
    val uploadMbps: Double?,
    val pingMs: Long,
    val jitterMs: Long,
    val serverName: String,
    val serverSponsor: String? = null,
) {
    val serverLabel: String
        get() = if (serverSponsor.isNullOrBlank()) serverName else "$serverName • $serverSponsor"
}

private const val BROWSER_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
private const val SERVER_LIST_URL =
    "https://www.speedtest.net/api/js/servers?engine=js&limit=20"
private const val DOWNLOAD_THREADS = 4
private const val UPLOAD_THREADS = 4
private const val DOWNLOAD_DURATION_MS = 8_000L
private const val UPLOAD_DURATION_MS = 6_000L
private const val MAX_DOWNLOAD_BYTES = 50_000_000L
private const val MAX_UPLOAD_BYTES = 15_000_000L
private const val DOWNLOAD_BUFFER_BYTES = 64 * 1024
private const val UPLOAD_BLOCK_BYTES = 512 * 1024
private const val UPLOAD_CHUNK_BYTES = 32 * 1024

private data class SpeedServer(
    val host: String,
    val name: String,
    val sponsor: String,
    val distance: Double,
    val https: Boolean,
)

fun runSpeedTest(onProgress: (SpeedTestProgress) -> Unit): Result<SpeedTestResult> = runCatching {
    val ookla = runCatching { runOoklaTest(onProgress) }
    ookla.getOrElse { error ->
        onProgress(
            SpeedTestProgress(
                phaseTitle = "Beralih ke server cadangan",
                detail = "Server Speedtest tidak terjangkau (${error.message ?: "gangguan jaringan"}). Mencoba Cloudflare…",
                progress = 0.02f,
            )
        )
        runCloudflareSpeedTest(onProgress)
    }
}

private fun runOoklaTest(onProgress: (SpeedTestProgress) -> Unit): SpeedTestResult {
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Mencari server Speedtest",
            detail = "Memuat daftar server Speedtest (Ookla) terdekat…",
            progress = 0.02f,
        )
    )
    val servers = fetchOoklaServers()
    val ordered = servers.sortedBy { it.distance }
    val candidates = (ordered.filter { it.https } + ordered.filterNot { it.https }).take(8)
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Memilih server Speedtest",
            detail = "${servers.size} server ditemukan, menguji yang terdekat…",
            progress = 0.03f,
        )
    )

    var chosen: SpeedServer? = null
    var chosenLatency = Long.MAX_VALUE
    candidates.forEachIndexed { index, server ->
        onProgress(
            SpeedTestProgress(
                phaseTitle = "Memilih server Speedtest",
                detail = "Menguji ${server.name} (${index + 1}/${candidates.size})…",
                progress = 0.03f + 0.04f * (index.toFloat() / candidates.size),
            )
        )
        val latency = runCatching { pingServer(server.host) }.getOrNull() ?: return@forEachIndexed
        if (latency < chosenLatency) {
            chosenLatency = latency
            chosen = server
        }
    }
    val server = chosen ?: error("Tidak ada server Speedtest yang merespons")
    val serverLabel = if (server.sponsor.isBlank()) server.name else "${server.name} • ${server.sponsor}"
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Mengukur ping",
            detail = "Server terpilih: $serverLabel",
            progress = 0.08f,
        )
    )

    val samples = mutableListOf<Long>()
    for (i in 1..5) {
        val ms = pingServer(server.host)
        samples += ms
        val valid = samples.drop(1).ifEmpty { samples }
        onProgress(
            SpeedTestProgress(
                phaseTitle = "Mengukur ping",
                detail = "Percobaan $i dari 5: $ms ms",
                progress = 0.08f + 0.07f * (i / 5f),
                livePingMs = valid.average().roundToLong(),
            )
        )
    }
    val pingSamples = samples.drop(1).ifEmpty { samples }
    val ping = pingSamples.average().roundToLong()
    val jitter = if (pingSamples.size >= 2) {
        pingSamples.zipWithNext().sumOf { (a, b) -> abs(a - b) } / (pingSamples.size - 1)
    } else {
        0L
    }
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Mengukur ping",
            detail = "Ping $ping ms • Jitter $jitter ms • $serverLabel",
            progress = 0.15f,
            livePingMs = ping,
        )
    )

    val downloadMbps = measureOoklaDownload(server.host, ping, onProgress)
    val uploadMbps = runCatching { measureOoklaUpload(server.host, ping, onProgress) }.getOrNull()
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Selesai",
            detail = "Tes selesai • ${formatTestMbps(downloadMbps)} Mbps • $serverLabel",
            progress = 1f,
            liveMbps = uploadMbps ?: downloadMbps,
            livePingMs = ping,
        )
    )
    return SpeedTestResult(
        downloadMbps = downloadMbps,
        uploadMbps = uploadMbps,
        pingMs = ping,
        jitterMs = jitter,
        serverName = server.name,
        serverSponsor = server.sponsor.ifBlank { null },
    )
}

private fun fetchOoklaServers(): List<SpeedServer> {
    val connection = openGet(SERVER_LIST_URL, connectTimeout = 6000, readTimeout = 8000).apply {
        setRequestProperty("Accept", "application/json, text/plain, */*")
        setRequestProperty("Referer", "https://www.speedtest.net/")
    }
    val body = try {
        if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
        connection.inputStream.bufferedReader().use { it.readText() }
    } finally {
        runCatching { connection.disconnect() }
    }
    val array = JSONArray(body)
    val servers = mutableListOf<SpeedServer>()
    for (i in 0 until array.length()) {
        val item = array.optJSONObject(i) ?: continue
        val name = item.optString("name").trim()
        if (name.isEmpty()) continue
        val sponsor = item.optString("sponsor").trim()
        val host = item.optString("host").trim().ifEmpty {
            runCatching {
                val parsed = URL(item.optString("url").trim())
                if (parsed.port > 0) "${parsed.host}:${parsed.port}" else parsed.host
            }.getOrDefault("")
        }
        if (host.isEmpty()) continue
        val https = when (val value = item.opt("https_functional")) {
            is Boolean -> value
            is Number -> value.toInt() != 0
            is String -> value == "1" || value.equals("true", ignoreCase = true)
            else -> false
        }
        val distance = item.optDouble("distance", Double.MAX_VALUE).let {
            if (it.isNaN()) Double.MAX_VALUE else it
        }
        servers += SpeedServer(
            host = host,
            name = name,
            sponsor = sponsor,
            distance = distance,
            https = https,
        )
    }
    if (servers.isEmpty()) error("Daftar server Speedtest kosong")
    return servers
}

private fun pingServer(host: String): Long {
    val start = System.nanoTime()
    val connection = openGet("${hostBaseUrl(host)}/speedtest/latency.txt", 5000, 5000)
    try {
        if (connection.responseCode !in 200..299) error("HTTP ${connection.responseCode}")
        connection.inputStream.use { it.readBytes() }
    } finally {
        runCatching { connection.disconnect() }
    }
    return ((System.nanoTime() - start) / 1_000_000).coerceAtLeast(0L)
}

private fun measureOoklaDownload(
    host: String,
    pingMs: Long,
    onProgress: (SpeedTestProgress) -> Unit,
): Double {
    val url = "${hostBaseUrl(host)}/speedtest/random4000x4000.jpg"
    val total = AtomicLong(0)
    val stop = AtomicBoolean(false)
    val active = Collections.synchronizedList(mutableListOf<HttpURLConnection>())
    val executor = Executors.newFixedThreadPool(DOWNLOAD_THREADS)
    val startNs = System.nanoTime()
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Menguji kecepatan unduh",
            detail = "Membuka $DOWNLOAD_THREADS koneksi ke server…",
            progress = 0.16f,
            livePingMs = pingMs,
        )
    )
    repeat(DOWNLOAD_THREADS) {
        executor.execute {
            var connection: HttpURLConnection? = null
            runCatching {
                while (!stop.get() && total.get() < MAX_DOWNLOAD_BYTES) {
                    val current = openGet(url, 8000, 12000).apply {
                        setRequestProperty("Accept", "*/*")
                    }
                    connection = current
                    active.add(current)
                    try {
                        if (current.responseCode !in 200..299) error("HTTP ${current.responseCode}")
                        current.inputStream.use { input ->
                            val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                            while (!stop.get()) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (total.addAndGet(read.toLong()) >= MAX_DOWNLOAD_BYTES) {
                                    stop.set(true)
                                    break
                                }
                            }
                        }
                    } finally {
                        active.remove(current)
                        runCatching { current.disconnect() }
                    }
                    if (stop.get()) break
                }
            }.onFailure {
                runCatching { connection?.disconnect() }
            }
        }
    }

    while (true) {
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000
        val bytes = total.get()
        if (elapsedMs >= DOWNLOAD_DURATION_MS || bytes >= MAX_DOWNLOAD_BYTES) break
        runCatching { Thread.sleep(120) }
        val nowElapsedMs = (System.nanoTime() - startNs) / 1_000_000
        val nowBytes = total.get()
        val seconds = nowElapsedMs / 1000.0
        val liveMbps = if (seconds > 0.05) (nowBytes * 8.0 / 1_000_000.0) / seconds else 0.0
        val fraction = maxOf(
            nowElapsedMs.toFloat() / DOWNLOAD_DURATION_MS,
            nowBytes.toFloat() / MAX_DOWNLOAD_BYTES,
        ).coerceIn(0f, 1f)
        onProgress(
            SpeedTestProgress(
                phaseTitle = "Menguji kecepatan unduh",
                detail = "${formatBytes(nowBytes)} terunduh • ${formatTestMbps(liveMbps)} Mbps",
                progress = 0.15f + 0.50f * fraction,
                liveMbps = liveMbps,
                livePingMs = pingMs,
            )
        )
    }
    val elapsedAtStopMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
    stop.set(true)
    synchronized(active) { active.toList() }.forEach { runCatching { it.disconnect() } }
    executor.shutdownNow()
    runCatching { executor.awaitTermination(1, TimeUnit.SECONDS) }

    val bytes = total.get()
    if (bytes <= 0L) error("Server Speedtest tidak mengirim data unduh")
    val downloadMbps = (bytes * 8.0 / 1_000_000.0) / (elapsedAtStopMs / 1000.0)
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Unduh selesai",
            detail = "${formatBytes(bytes)} terunduh • ${formatTestMbps(downloadMbps)} Mbps",
            progress = 0.65f,
            liveMbps = downloadMbps,
            livePingMs = pingMs,
        )
    )
    return downloadMbps
}

private fun measureOoklaUpload(
    host: String,
    pingMs: Long,
    onProgress: (SpeedTestProgress) -> Unit,
): Double? {
    val url = "${hostBaseUrl(host)}/speedtest/upload.php"
    val total = AtomicLong(0)
    val stop = AtomicBoolean(false)
    val active = Collections.synchronizedList(mutableListOf<HttpURLConnection>())
    val executor = Executors.newFixedThreadPool(UPLOAD_THREADS)
    val payload = ByteArray(UPLOAD_BLOCK_BYTES)
    Random(42L).nextBytes(payload)
    val startNs = System.nanoTime()
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Menguji kecepatan unggah",
            detail = "Mengirim data ke $UPLOAD_THREADS jalur…",
            progress = 0.66f,
            livePingMs = pingMs,
        )
    )
    repeat(UPLOAD_THREADS) {
        executor.execute {
            var connection: HttpURLConnection? = null
            runCatching {
                while (!stop.get() && total.get() < MAX_UPLOAD_BYTES) {
                    val current = (URL(url).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        doOutput = true
                        connectTimeout = 8000
                        readTimeout = 12000
                        useCaches = false
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", BROWSER_UA)
                        setRequestProperty("Content-Type", "application/octet-stream")
                        setRequestProperty("Accept-Encoding", "identity")
                        setFixedLengthStreamingMode(UPLOAD_BLOCK_BYTES)
                    }
                    connection = current
                    active.add(current)
                    try {
                        current.connect()
                        current.outputStream.use { output ->
                            var offset = 0
                            while (offset < payload.size && !stop.get()) {
                                val count = minOf(UPLOAD_CHUNK_BYTES, payload.size - offset)
                                output.write(payload, offset, count)
                                offset += count
                                if (total.addAndGet(count.toLong()) >= MAX_UPLOAD_BYTES) {
                                    stop.set(true)
                                    break
                                }
                            }
                            output.flush()
                        }
                        if (!stop.get()) {
                            runCatching { current.inputStream.use { it.readBytes() } }
                        }
                    } finally {
                        active.remove(current)
                        runCatching { current.disconnect() }
                    }
                }
            }.onFailure {
                runCatching { connection?.disconnect() }
            }
        }
    }

    while (true) {
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000
        val bytes = total.get()
        if (elapsedMs >= UPLOAD_DURATION_MS || bytes >= MAX_UPLOAD_BYTES) break
        runCatching { Thread.sleep(120) }
        val nowElapsedMs = (System.nanoTime() - startNs) / 1_000_000
        val nowBytes = total.get()
        val seconds = nowElapsedMs / 1000.0
        val liveMbps = if (seconds > 0.05) (nowBytes * 8.0 / 1_000_000.0) / seconds else 0.0
        val fraction = maxOf(
            nowElapsedMs.toFloat() / UPLOAD_DURATION_MS,
            nowBytes.toFloat() / MAX_UPLOAD_BYTES,
        ).coerceIn(0f, 1f)
        onProgress(
            SpeedTestProgress(
                phaseTitle = "Menguji kecepatan unggah",
                detail = "${formatBytes(nowBytes)} terkirim • ${formatTestMbps(liveMbps)} Mbps",
                progress = 0.65f + 0.35f * fraction,
                liveMbps = liveMbps,
                livePingMs = pingMs,
            )
        )
    }
    val elapsedAtStopMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
    stop.set(true)
    synchronized(active) { active.toList() }.forEach { runCatching { it.disconnect() } }
    executor.shutdownNow()
    runCatching { executor.awaitTermination(1, TimeUnit.SECONDS) }

    val bytes = total.get()
    if (bytes <= 0L) return null
    val uploadMbps = (bytes * 8.0 / 1_000_000.0) / (elapsedAtStopMs / 1000.0)
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Unggah selesai",
            detail = "${formatBytes(bytes)} terkirim • ${formatTestMbps(uploadMbps)} Mbps",
            progress = 1f,
            liveMbps = uploadMbps,
            livePingMs = pingMs,
        )
    )
    return uploadMbps
}

private fun runCloudflareSpeedTest(onProgress: (SpeedTestProgress) -> Unit): SpeedTestResult {
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Mengukur ping cadangan",
            detail = "Mengirim paket uji ke Cloudflare…",
            progress = 0.03f,
        )
    )
    val pings = mutableListOf<Long>()
    for (i in 1..4) {
        val ms = pingCloudflare()
        pings += ms
        onProgress(
            SpeedTestProgress(
                phaseTitle = "Mengukur ping cadangan",
                detail = "Percobaan $i dari 4: $ms ms",
                progress = 0.03f + 0.05f * (i / 4f),
                livePingMs = pings.minOrNull(),
            )
        )
    }
    val samples = pings.drop(1).ifEmpty { pings }
    val ping = samples.average().roundToLong()
    val jitter = if (samples.size >= 2) {
        samples.zipWithNext().sumOf { (a, b) -> abs(a - b) } / (samples.size - 1)
    } else {
        0L
    }
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Mengukur ping cadangan",
            detail = "Ping $ping ms • Jitter $jitter ms",
            progress = 0.15f,
            livePingMs = ping,
        )
    )

    val expectedDownload = 10_000_000L
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Menguji kecepatan unduh",
            detail = "Mengunduh ${formatBytes(expectedDownload)} dari Cloudflare…",
            progress = 0.16f,
            livePingMs = ping,
        )
    )
    val downloadMbps = run {
        val connection = openGet(
            "https://speed.cloudflare.com/__down?bytes=$expectedDownload",
            connectTimeout = 10000,
            readTimeout = 25000,
        )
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
                            SpeedTestProgress(
                                phaseTitle = "Menguji kecepatan unduh",
                                detail = "${formatBytes(total)} dari ${formatBytes(expectedDownload)} terunduh",
                                progress = 0.15f + 0.50f * fraction,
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
            runCatching { connection.disconnect() }
        }
    }
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Unduh selesai",
            detail = "${formatTestMbps(downloadMbps)} Mbps • ${formatBytes(expectedDownload)} data",
            progress = 0.65f,
            liveMbps = downloadMbps,
            livePingMs = ping,
        )
    )

    val payloadSize = 2_000_000
    val uploadMbps = runCatching {
        val payload = ByteArray(payloadSize)
        Random(42L).nextBytes(payload)
        val connection = openGet("https://speed.cloudflare.com/__up", 10000, 25000).apply {
            requestMethod = "POST"
            doOutput = true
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
                            SpeedTestProgress(
                                phaseTitle = "Menguji kecepatan unggah",
                                detail = "${formatBytes(sent.toLong())} dari ${formatBytes(payloadSize.toLong())} terkirim",
                                progress = 0.65f + 0.35f * fraction,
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
            runCatching { connection.disconnect() }
        }
    }.getOrNull()
    onProgress(
        SpeedTestProgress(
            phaseTitle = "Selesai",
            detail = "Tes selesai • Ping $ping ms",
            progress = 1f,
            liveMbps = uploadMbps ?: downloadMbps,
            livePingMs = ping,
        )
    )
    return SpeedTestResult(
        downloadMbps = downloadMbps,
        uploadMbps = uploadMbps,
        pingMs = ping,
        jitterMs = jitter,
        serverName = "Cloudflare",
        serverSponsor = "Server cadangan",
    )
}

private fun pingCloudflare(): Long {
    val start = System.nanoTime()
    val connection = openGet(
        "https://speed.cloudflare.com/__down?bytes=0",
        connectTimeout = 8000,
        readTimeout = 8000,
    )
    try {
        connection.inputStream.use { it.readBytes() }
    } finally {
        runCatching { connection.disconnect() }
    }
    return ((System.nanoTime() - start) / 1_000_000).coerceAtLeast(0L)
}

private fun openGet(
    url: String,
    connectTimeout: Int,
    readTimeout: Int,
): HttpURLConnection = (URL(url).openConnection() as HttpURLConnection).apply {
    requestMethod = "GET"
    this.connectTimeout = connectTimeout
    this.readTimeout = readTimeout
    useCaches = false
    instanceFollowRedirects = true
    setRequestProperty("User-Agent", BROWSER_UA)
    setRequestProperty("Accept-Encoding", "identity")
}

private fun hostBaseUrl(host: String): String {
    val cleaned = host.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .trimEnd('/')
    return "https://$cleaned"
}

private fun formatTestMbps(value: Double): String = String.format(Locale.US, "%.1f", value)
