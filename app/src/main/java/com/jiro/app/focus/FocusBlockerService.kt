package com.jiro.app.focus

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.content.Context
import android.os.SystemClock

class FocusBlockerService : AccessibilityService() {
    private val blockedPackages = setOf(
        "com.instagram.android",
        "com.facebook.katana",
        "com.facebook.orca",
        "com.facebook.lite",
        "com.twitter.android",
        "com.x.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.pinterest",
        "com.google.android.youtube",
        "com.google.android.apps.youtube.music",
        "com.threads"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val prefs = getSharedPreferences("jiro_focus_lock", Context.MODE_PRIVATE)
        val active = prefs.getBoolean("active", false)
        val endAt = prefs.getLong("end_at", 0L)
        if (!active) return
        if (endAt <= System.currentTimeMillis()) {
            prefs.edit().putBoolean("active", false).remove("end_at").apply()
            return
        }
        val packageName = event.packageName?.toString() ?: return
        if (packageName in blockedPackages) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
    }

    override fun onInterrupt() = Unit
}
