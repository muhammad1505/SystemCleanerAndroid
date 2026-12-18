package com.example.systemcleaner.data

import android.app.ActivityManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.provider.MediaStore
import androidx.core.graphics.drawable.toBitmap
import java.util.Locale
import kotlin.math.abs

data class StorageInfo(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
) {
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
    val freeFraction: Float get() = if (totalBytes > 0) freeBytes.toFloat() / totalBytes else 0f
}

data class MemoryInfo(
    val totalBytes: Long,
    val availBytes: Long,
    val lowMemory: Boolean,
) {
    val usedBytes: Long get() = (totalBytes - availBytes).coerceAtLeast(0)
    val usedFraction: Float get() = if (totalBytes > 0) usedBytes.toFloat() / totalBytes else 0f
}

data class BatteryInfo(
    val percent: Int,
    val temperatureC: Float,
    val isCharging: Boolean,
    val statusLabel: String,
    val healthLabel: String,
    val voltageMv: Int,
)

data class NetworkInfo(
    val connected: Boolean,
    val transportLabel: String,
    val detailLabel: String,
    val isMetered: Boolean,
)

data class AppEntry(
    val label: String,
    val packageName: String,
    val isSystem: Boolean,
    val icon: Bitmap? = null,
)

data class MediaItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val category: String,
    val dateModified: Long,
)

data class MediaCategory(
    val key: String,
    val label: String,
    val items: List<MediaItem>,
) {
    val totalBytes: Long get() = items.sumOf { it.sizeBytes }
    val count: Int get() = items.size
}

data class WhatsAppScan(
    val categories: List<MediaCategory>,
    val items: List<MediaItem>,
) {
    val totalBytes: Long get() = categories.sumOf { it.totalBytes }
    val totalCount: Int get() = categories.sumOf { it.count }
}

data class HealthSnapshot(
    val score: Int,
    val label: String,
    val summary: String,
)

fun loadStorage(): StorageInfo {
    val stat = StatFs(Environment.getDataDirectory().path)
    val total = stat.totalBytes
    val free = stat.availableBytes
    return StorageInfo(totalBytes = total, freeBytes = free, usedBytes = (total - free).coerceAtLeast(0))
}

fun loadMemory(context: Context): MemoryInfo {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    return MemoryInfo(totalBytes = mi.totalMem, availBytes = mi.availMem, lowMemory = mi.lowMemory)
}

@Suppress("DEPRECATION")
fun loadBattery(context: Context): BatteryInfo {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 } ?: 0
    }
    val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        ?: BatteryManager.BATTERY_STATUS_UNKNOWN
    val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
    val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL || plugged != 0
    val statusLabel = when {
        status == BatteryManager.BATTERY_STATUS_FULL -> "Penuh"
        charging -> "Mengisi daya"
        status == BatteryManager.BATTERY_STATUS_DISCHARGING -> "Menggunakan baterai"
        else -> "Tidak diketahui"
    }
    val healthLabel = when (health) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Baik"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Terlalu panas"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Perlu diganti"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Tegangan berlebih"
        BatteryManager.BATTERY_HEALTH_COLD -> "Terlalu dingin"
        else -> "Tidak diketahui"
    }
    return BatteryInfo(
        percent = percent.coerceIn(0, 100),
        temperatureC = tempTenths / 10f,
        isCharging = charging,
        statusLabel = statusLabel,
        healthLabel = healthLabel,
        voltageMv = voltage,
    )
}

fun loadNetwork(context: Context): NetworkInfo {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork
    val caps = network?.let { cm.getNetworkCapabilities(it) }
    if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
        return NetworkInfo(false, "Tidak terhubung", "Aktifkan Wi-Fi atau data seluler", true)
    }
    val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    val transport = when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Seluler"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        else -> "Jaringan"
    }
    val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    val detail = if (validated) "Terhubung • Internet aktif" else "Terhubung • Memeriksa internet"
    return NetworkInfo(true, transport, detail, metered)
}

fun loadApps(context: Context, loadIcons: Boolean = true): List<AppEntry> {
    val pm = context.getPackageManager()
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = pm.queryIntentActivities(intent, 0)
    val own = context.packageName
    return resolved.mapNotNull { info ->
        val activity = info.activityInfo ?: return@mapNotNull null
        if (activity.packageName == own) return@mapNotNull null
        val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { activity.packageName }
        val isSystem = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val icon = if (loadIcons) {
            runCatching {
                info.loadIcon(pm).toBitmap(96, 96, Bitmap.Config.ARGB_8888)
            }.getOrNull()
        } else {
            null
        }
        AppEntry(label = label, packageName = activity.packageName, isSystem = isSystem, icon = icon)
    }.distinctBy { it.packageName }
        .sortedWith(compareBy<AppEntry> { it.isSystem }.thenBy { it.label.lowercase(Locale.getDefault()) })
}

fun mediaPermissions(): Array<String> =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_VIDEO,
            android.Manifest.permission.READ_MEDIA_AUDIO,
        )
    } else {
        arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
    }

fun hasMediaPermission(context: Context): Boolean = mediaPermissions().all { permission ->
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}

fun scanAllMedia(context: Context): WhatsAppScan = scanMedia(context, whatsAppOnly = false)

fun scanWhatsAppMedia(context: Context): WhatsAppScan = scanMedia(context, whatsAppOnly = true)

private fun scanMedia(context: Context, whatsAppOnly: Boolean): WhatsAppScan {
    val items = mutableListOf<MediaItem>()
    val collection = MediaStore.Files.getContentUri("external")
    val projection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.DATE_MODIFIED,
    )
    val selection: String?
    val args: Array<String>?
    if (whatsAppOnly) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selection = "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            args = arrayOf("%WhatsApp%")
        } else {
            @Suppress("DEPRECATION")
            val dataColumn = MediaStore.MediaColumns.DATA
            selection = "$dataColumn LIKE ?"
            args = arrayOf("%WhatsApp%")
        }
    } else {
        selection = null
        args = null
    }
    try {
        context.contentResolver.query(collection, projection, selection, args, "${MediaStore.MediaColumns.SIZE} DESC")?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val mimeIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val dateIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
            while (cursor.moveToNext()) {
                val mime = cursor.getString(mimeIdx) ?: ""
                val name = cursor.getString(nameIdx) ?: "Media"
                val path = name.lowercase(Locale.US)
                val category = when {
                    mime.startsWith("image/") && (path.contains("sticker") || path.contains("stiker")) -> "Stiker"
                    mime.startsWith("image/") -> "Foto"
                    mime.startsWith("video/") -> "Video"
                    mime.startsWith("audio/") -> "Audio"
                    else -> "Dokumen"
                }
                val id = cursor.getLong(idIdx)
                val mediaUri = when {
                    mime.startsWith("image/") -> ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    mime.startsWith("video/") -> ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    mime.startsWith("audio/") -> ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    else -> ContentUris.withAppendedId(collection, id)
                }
                items += MediaItem(
                    id = id,
                    uri = mediaUri,
                    name = name,
                    sizeBytes = cursor.getLong(sizeIdx),
                    category = category,
                    dateModified = cursor.getLong(dateIdx),
                )
            }
        }
    } catch (_: SecurityException) {
        return WhatsAppScan(emptyList(), emptyList())
    } catch (_: Exception) {
        return WhatsAppScan(emptyList(), emptyList())
    }
    val categories = listOf("Foto", "Video", "Audio", "Dokumen", "Stiker").map { key ->
        MediaCategory(key = key, label = key, items = items.filter { it.category == key })
    }
    return WhatsAppScan(categories = categories, items = items.sortedByDescending { it.sizeBytes })
}

fun computeHealth(storage: StorageInfo, memory: MemoryInfo, battery: BatteryInfo, network: NetworkInfo): HealthSnapshot {
    val storageScore = (storage.freeFraction * 100).coerceIn(0f, 100f)
    val memoryScore = if (memory.totalBytes > 0) (memory.availBytes.toFloat() / memory.totalBytes * 100).coerceIn(0f, 100f) else 50f
    val batteryScore = when {
        battery.temperatureC >= 43f -> 40f
        battery.percent >= 20 -> 90f
        else -> 60f
    }
    val networkScore = if (network.connected) 90f else 55f
    val raw = storageScore * 0.35f + memoryScore * 0.25f + batteryScore * 0.25f + networkScore * 0.15f
    val score = raw.coerceIn(0f, 100f).toInt()
    val label = when {
        score >= 80 -> "Baik"
        score >= 60 -> "Cukup"
        else -> "Perlu perhatian"
    }
    val summary = when {
        score >= 80 -> "Perangkat berjalan sehat dan terkendali."
        score >= 60 -> "Ada beberapa hal yang bisa dioptimalkan."
        else -> "Ruang penyimpanan atau memori perlu perhatian."
    }
    return HealthSnapshot(score = score, label = label, summary = summary)
}

fun formatBytes(bytes: Long): String {
    if (bytes < 0) return "0 B"
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        bytes >= gb -> String.format(Locale.US, "%.1f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.0f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
}

fun formatSignedBytes(delta: Long): String = when {
    delta > 0 -> "+${formatBytes(delta)}"
    delta < 0 -> "-${formatBytes(-delta)}"
    else -> "0 B"
}

fun formatGbps(bytes: Long): String = formatBytes(bytes)

fun formatDuration(ms: Long): String {
    val totalMinutes = ms / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 -> "${hours}j ${minutes}m"
        else -> "${minutes}m"
    }
}

fun monogramColors(packageName: String): Int = abs(packageName.hashCode()) % 3
