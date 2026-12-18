package com.example.systemcleaner.data

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class CacheAutoClearService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        CacheAutoClear.onServiceConnected(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        CacheAutoClear.onAccessibilityEvent(event)
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        CacheAutoClear.onServiceDisconnected(this)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        CacheAutoClear.onServiceDisconnected(this)
        super.onDestroy()
    }
}
