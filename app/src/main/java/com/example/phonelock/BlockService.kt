package com.example.phonelock

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class BlockService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        try {
            val app = event.packageName?.toString() ?: return
            if (Lock.remaining(this) == 0L || app in Lock.allowed(this)) return
            startActivity(Intent(this, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Lock.clear(this) // fail open
        }
    }

    override fun onInterrupt() {}
}
