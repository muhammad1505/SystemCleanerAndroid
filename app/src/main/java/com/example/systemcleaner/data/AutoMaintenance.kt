package com.example.systemcleaner.data

import android.app.ActivityManager
import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

data class AutoSettings(
    val autoClean: Boolean = false,
    val autoRam: Boolean = false,
)

data class MaintenanceRecord(
    val lastRunMs: Long,
    val cleanedBytes: Long,
    val cleanRan: Boolean,
    val ramRan: Boolean,
    val ramBefore: Long,
    val ramAfter: Long,
    val trimmedCount: Int,
    val emptyFoldersRemoved: Int = 0,
)

data class TrimResult(
    val attempted: Int,
    val availableBefore: Long,
    val availableAfter: Long,
)

data class LocalCleanupResult(
    val cacheBytes: Long,
    val emptyFoldersRemoved: Int,
    val emptyFoldersFailed: Int,
)

private const val PREFS_NAME = "auto_maintenance_prefs"
private const val KEY_AUTO_CLEAN = "auto_clean_enabled"
private const val KEY_AUTO_RAM = "auto_ram_enabled"
private const val KEY_LAST_RUN = "last_run_ms"
private const val KEY_LAST_CLEANED = "last_cleaned_bytes"
private const val KEY_LAST_CLEAN_RAN = "last_clean_ran"
private const val KEY_LAST_RAM_RAN = "last_ram_ran"
private const val KEY_LAST_RAM_BEFORE = "last_ram_before"
private const val KEY_LAST_RAM_AFTER = "last_ram_after"
private const val KEY_LAST_TRIMMED = "last_trimmed_count"
private const val KEY_LAST_EMPTY_FOLDERS = "last_empty_folders_removed"
private const val WORK_NAME = "auto_maintenance_periodic"

private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

fun loadAutoSettings(context: Context): AutoSettings {
    val p = prefs(context)
    return AutoSettings(
        autoClean = p.getBoolean(KEY_AUTO_CLEAN, false),
        autoRam = p.getBoolean(KEY_AUTO_RAM, false),
    )
}

fun saveAutoSettings(context: Context, settings: AutoSettings) {
    prefs(context).edit()
        .putBoolean(KEY_AUTO_CLEAN, settings.autoClean)
        .putBoolean(KEY_AUTO_RAM, settings.autoRam)
        .apply()
    updateMaintenanceSchedule(context)
}

fun loadLastMaintenance(context: Context): MaintenanceRecord? {
    val p = prefs(context)
    val lastRun = p.getLong(KEY_LAST_RUN, 0L)
    if (lastRun <= 0L) return null
    return MaintenanceRecord(
        lastRunMs = lastRun,
        cleanedBytes = p.getLong(KEY_LAST_CLEANED, 0L),
        cleanRan = p.getBoolean(KEY_LAST_CLEAN_RAN, false),
        ramRan = p.getBoolean(KEY_LAST_RAM_RAN, false),
        ramBefore = p.getLong(KEY_LAST_RAM_BEFORE, 0L),
        ramAfter = p.getLong(KEY_LAST_RAM_AFTER, 0L),
        trimmedCount = p.getInt(KEY_LAST_TRIMMED, 0),
        emptyFoldersRemoved = p.getInt(KEY_LAST_EMPTY_FOLDERS, 0),
    )
}

fun recordMaintenance(
    context: Context,
    cleanedBytes: Long,
    cleanRan: Boolean,
    ramBefore: Long,
    ramAfter: Long,
    ramRan: Boolean,
    trimmedCount: Int,
    emptyFoldersRemoved: Int = 0,
) {
    prefs(context).edit()
        .putLong(KEY_LAST_RUN, System.currentTimeMillis())
        .putLong(KEY_LAST_CLEANED, cleanedBytes)
        .putBoolean(KEY_LAST_CLEAN_RAN, cleanRan)
        .putBoolean(KEY_LAST_RAM_RAN, ramRan)
        .putLong(KEY_LAST_RAM_BEFORE, ramBefore)
        .putLong(KEY_LAST_RAM_AFTER, ramAfter)
        .putInt(KEY_LAST_TRIMMED, trimmedCount)
        .putInt(KEY_LAST_EMPTY_FOLDERS, emptyFoldersRemoved)
        .apply()
}

fun clearAppCache(context: Context): Long {
    val app = context.applicationContext
    val dirs = mutableListOf<File>()
    app.cacheDir?.let { dirs += it }
    app.externalCacheDirs?.filterNotNull()?.forEach { dirs += it }
    var freed = 0L
    dirs.distinctBy { it.absolutePath }.forEach { dir -> freed += clearDirectory(dir) }
    return freed
}

fun runLocalStorageCleanup(context: Context): LocalCleanupResult {
    val app = context.applicationContext
    val cacheBytes = clearAppCache(app)
    val folders = cleanupAllGrantedEmptyFolders(app)
    return LocalCleanupResult(
        cacheBytes = cacheBytes,
        emptyFoldersRemoved = folders.removed,
        emptyFoldersFailed = folders.failed,
    )
}

private fun clearDirectory(dir: File): Long {
    val children = dir.listFiles() ?: return 0L
    var freed = 0L
    children.forEach { child ->
        if (child.isDirectory) {
            freed += clearDirectory(child)
            runCatching { child.delete() }
        } else {
            val length = child.length()
            if (runCatching { child.delete() }.getOrDefault(false)) freed += length
        }
    }
    return freed
}

fun trimBackgroundProcesses(context: Context): TrimResult {
    val app = context.applicationContext
    val activityManager = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val before = loadMemory(app).availBytes
    val packages = runCatching {
        loadApps(app, loadIcons = false).filter { !it.isSystem }.map { it.packageName }
    }.getOrDefault(emptyList())
    var attempted = 0
    packages.forEach { pkg ->
        runCatching {
            activityManager.killBackgroundProcesses(pkg)
            attempted++
        }
    }
    runCatching { Thread.sleep(250) }
    val after = loadMemory(app).availBytes
    return TrimResult(attempted = attempted, availableBefore = before, availableAfter = after)
}

fun updateMaintenanceSchedule(context: Context) {
    val app = context.applicationContext
    val settings = loadAutoSettings(app)
    val workManager = WorkManager.getInstance(app)
    if (!settings.autoClean && !settings.autoRam) {
        workManager.cancelUniqueWork(WORK_NAME)
        return
    }
    val request = PeriodicWorkRequestBuilder<AutoMaintenanceWorker>(15, TimeUnit.MINUTES)
        .setConstraints(
            Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()
        )
        .build()
    workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
}

class AutoMaintenanceWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val app = applicationContext
            val settings = loadAutoSettings(app)
            if (!settings.autoClean && !settings.autoRam) return@withContext Result.success()
            val before = loadMemory(app).availBytes
            val cleanup = if (settings.autoClean) runLocalStorageCleanup(app) else null
            val trim = if (settings.autoRam) trimBackgroundProcesses(app) else null
            val after = loadMemory(app).availBytes
            recordMaintenance(
                context = app,
                cleanedBytes = cleanup?.cacheBytes ?: 0L,
                cleanRan = settings.autoClean,
                ramBefore = before,
                ramAfter = after,
                ramRan = settings.autoRam,
                trimmedCount = trim?.attempted ?: 0,
                emptyFoldersRemoved = cleanup?.emptyFoldersRemoved ?: 0,
            )
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
