package com.example.systemcleaner.data

import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import android.os.storage.StorageManager

data class AppCacheInfo(
    val packageName: String,
    val label: String,
    val cacheBytes: Long,
    val dataBytes: Long,
    val isSystem: Boolean,
)

@Suppress("DEPRECATION")
fun hasUsageAccess(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
    }.getOrDefault(AppOpsManager.MODE_DEFAULT)
    return mode == AppOpsManager.MODE_ALLOWED
}

fun loadAppCacheInfo(context: Context, apps: List<AppEntry>): List<AppCacheInfo> {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !hasUsageAccess(context)) return emptyList()
    val statsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        ?: return emptyList()
    val user = Process.myUserHandle()
    return apps.mapNotNull { app ->
        val stats = runCatching {
            statsManager.queryStatsForPackage(StorageManager.UUID_DEFAULT, app.packageName, user)
        }.getOrNull() ?: return@mapNotNull null
        AppCacheInfo(
            packageName = app.packageName,
            label = app.label,
            cacheBytes = stats.cacheBytes,
            dataBytes = stats.dataBytes,
            isSystem = app.isSystem,
        )
    }.sortedByDescending { it.cacheBytes }
}

fun totalOtherAppCacheBytes(context: Context): Long? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !hasUsageAccess(context)) return null
    val apps = loadApps(context, loadIcons = false)
    return loadAppCacheInfo(context, apps)
        .filter { it.packageName != context.packageName }
        .sumOf { it.cacheBytes }
}
