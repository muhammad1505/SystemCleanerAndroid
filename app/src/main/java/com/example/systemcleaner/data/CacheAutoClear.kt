package com.example.systemcleaner.data

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

data class CacheClearTarget(
    val packageName: String,
    val label: String,
)

data class CacheClearStatus(
    val running: Boolean = false,
    val total: Int = 0,
    val processed: Int = 0,
    val cleared: Int = 0,
    val failed: Int = 0,
    val currentLabel: String? = null,
)

/**
 * Menghapus cache aplikasi lain lewat layanan aksesibilitas.
 * System Cleaner membuka halaman Setelan tiap aplikasi, lalu layanan menekan
 * tombol "Hapus cache" di halaman Setelan tersebut. Tidak ada penghapusan
 * langsung ke folder data aplikasi lain.
 */
object CacheAutoClear {
    const val MAX_TARGETS = 8

    private const val STEP_TIMEOUT_MS = 12_000L
    private const val CHECK_DELAY_MS = 350L
    private const val ADVANCE_DELAY_MS = 700L
    private const val MAX_NODES = 600

    private val clearCacheLabels = setOf(
        "clear cache",
        "hapus cache",
        "kosongkan cache",
        "bersihkan cache",
    )
    private val storageLabels = setOf(
        "storage & cache",
        "penyimpanan & cache",
        "storage and cache",
        "penyimpanan dan cache",
        "storage",
        "penyimpanan",
    )

    @Volatile
    var status: CacheClearStatus = CacheClearStatus()
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var service: AccessibilityService? = null
    private var targets: List<CacheClearTarget> = emptyList()
    private var index = 0
    private var cleared = 0
    private var failed = 0
    private var storageClicked = false
    private var checkPending = false
    private var advancing = false
    private var timeout: Runnable? = null

    fun isServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context.applicationContext, CacheAutoClearService::class.java)
        val enabled = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
        }.getOrNull() ?: return false
        return enabled.split(':').any { entry ->
            ComponentName.unflattenFromString(entry.trim()) == expected
        }
    }

    fun start(context: Context, targets: List<CacheClearTarget>): Boolean {
        if (status.running) return false
        if (targets.isEmpty()) return false
        if (!isServiceEnabled(context)) return false
        appContext = context.applicationContext
        resetHandler()
        this.targets = targets
        index = 0
        cleared = 0
        failed = 0
        storageClicked = false
        status = CacheClearStatus(
            running = true,
            total = targets.size,
            currentLabel = targets.first().label,
        )
        launchCurrent()
        return true
    }

    fun cancel() {
        if (!status.running) return
        resetHandler()
        val total = targets.size
        val processed = index.coerceAtMost(total)
        targets = emptyList()
        status = status.copy(
            running = false,
            total = total,
            processed = processed,
            cleared = cleared,
            failed = failed + (total - processed),
            currentLabel = null,
        )
        returnToApp()
    }

    internal fun onServiceConnected(accessibilityService: AccessibilityService) {
        service = accessibilityService
        if (status.running) {
            scheduleCheck()
        }
    }

    internal fun onServiceDisconnected(accessibilityService: AccessibilityService) {
        if (service === accessibilityService) {
            service = null
        }
    }

    internal fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!status.running || event == null) return
        val packageName = event.packageName?.toString() ?: return
        if (!isSettingsPackage(packageName)) return
        scheduleCheck()
    }

    private fun isSettingsPackage(packageName: String): Boolean =
        packageName == "com.android.settings" ||
            packageName.endsWith(".settings") ||
            packageName.contains(".settings.")

    private fun resetHandler() {
        timeout?.let { handler.removeCallbacks(it) }
        timeout = null
        handler.removeCallbacksAndMessages(null)
        checkPending = false
        advancing = false
    }

    private fun scheduleCheck() {
        if (checkPending || advancing || !status.running) return
        checkPending = true
        handler.postDelayed({
            checkPending = false
            if (status.running && !advancing) {
                runCatching { inspectScreen() }
            }
        }, CHECK_DELAY_MS)
    }

    private fun scheduleTimeout() {
        timeout?.let { handler.removeCallbacks(it) }
        val runnable = Runnable {
            if (!status.running || advancing) return@Runnable
            if (service == null) {
                failed += targets.size - index
                index = targets.size
                finish()
                return@Runnable
            }
            failed++
            advance()
        }
        timeout = runnable
        handler.postDelayed(runnable, STEP_TIMEOUT_MS)
    }

    private fun launchCurrent() {
        val context = appContext ?: return
        val target = targets.getOrNull(index)
        if (target == null) {
            finish()
            return
        }
        storageClicked = false
        advancing = false
        status = status.copy(
            processed = index,
            cleared = cleared,
            failed = failed,
            currentLabel = target.label,
        )
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${target.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val opened = runCatching { context.startActivity(intent) }.isSuccess
        if (!opened) {
            failed++
            advance()
            return
        }
        scheduleTimeout()
        scheduleCheck()
    }

    private fun inspectScreen() {
        if (!status.running || advancing) return
        val svc = service ?: return
        val root = svc.rootInActiveWindow ?: return
        val rootPackage = root.packageName?.toString().orEmpty()
        if (!isSettingsPackage(rootPackage)) return

        val clearNode = findClickableNode(root, clearCacheLabels)
        if (clearNode != null) {
            if (clickNode(svc, clearNode)) {
                cleared++
                advancing = true
                timeout?.let { handler.removeCallbacks(it) }
                timeout = null
                handler.postDelayed({
                    advancing = false
                    if (status.running) advance()
                }, ADVANCE_DELAY_MS)
            }
            return
        }

        if (!storageClicked) {
            val storageNode = findClickableNode(root, storageLabels)
            if (storageNode != null && clickNode(svc, storageNode)) {
                storageClicked = true
                scheduleCheck()
            }
        }
    }

    private fun advance() {
        index++
        if (index >= targets.size) finish() else launchCurrent()
    }

    private fun finish() {
        timeout?.let { handler.removeCallbacks(it) }
        timeout = null
        val total = targets.size
        status = status.copy(
            running = false,
            total = total,
            processed = total,
            cleared = cleared,
            failed = failed,
            currentLabel = null,
        )
        targets = emptyList()
        returnToApp()
    }

    private fun returnToApp() {
        val context = appContext ?: return
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launch.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP,
        )
        runCatching { context.startActivity(launch) }
    }

    private fun findClickableNode(root: AccessibilityNodeInfo, labels: Set<String>): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val node = queue.removeFirst()
            visited++
            if (matches(node, labels)) {
                clickableTarget(node)?.let { return it }
            }
            var i = 0
            while (i < node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
                i++
            }
        }
        return null
    }

    private fun matches(node: AccessibilityNodeInfo, labels: Set<String>): Boolean {
        val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
        val description = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
        return (text.isNotEmpty() && labels.contains(text)) ||
            (description.isNotEmpty() && labels.contains(description))
    }

    private fun clickableTarget(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var depth = 0
        while (current != null && depth < 5) {
            if (current.isClickable && current.isEnabled) return current
            current = current.parent
            depth++
        }
        return null
    }

    private fun clickNode(svc: AccessibilityService, node: AccessibilityNodeInfo): Boolean {
        val clicked = runCatching {
            node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }.getOrDefault(false)
        if (clicked) return true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            if (bounds.width() > 0 && bounds.height() > 0) {
                val path = Path().apply {
                    moveTo(bounds.exactCenterX(), bounds.exactCenterY())
                }
                val gesture = GestureDescription.Builder()
                    .addStroke(GestureDescription.StrokeDescription(path, 0L, 80L))
                    .build()
                val dispatched = runCatching {
                    svc.dispatchGesture(gesture, null, null)
                }.getOrDefault(false)
                if (dispatched) return true
            }
        }
        return false
    }
}
