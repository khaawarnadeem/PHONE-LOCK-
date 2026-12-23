package com.example.phonelock

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.telecom.TelecomManager
import android.view.inputmethod.InputMethodManager

object Lock {
    const val MAX_MS = 12 * 60 * 60 * 1000L

    private fun prefs(c: Context) = c.getSharedPreferences("lock", Context.MODE_PRIVATE)

    fun start(c: Context, ms: Long) {
        val d = ms.coerceAtMost(MAX_MS)
        prefs(c).edit().putLong("end", System.currentTimeMillis() + d).putLong("length", d).apply()
    }

    // If the clock or saved data looks wrong, this returns 0 (unlocked).
    fun remaining(c: Context): Long {
        val left = prefs(c).getLong("end", 0) - System.currentTimeMillis()
        val length = prefs(c).getLong("length", 0).coerceAtMost(MAX_MS)
        return if (left in 1..length) left else 0
    }

    fun clear(c: Context) = prefs(c).edit().remove("end").apply()

    fun chosen(c: Context): Set<String> = prefs(c).getStringSet("apps", emptySet())!!.toSet()

    fun saveChosen(c: Context, apps: Set<String>) = prefs(c).edit().putStringSet("apps", apps).apply()

    fun camera(c: Context): String? = c.packageManager
        .resolveActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), 0)?.activityInfo?.packageName

    fun allowed(c: Context): Set<String> {
        val set = chosen(c).toMutableSet()
        set += listOf(c.packageName, "android", "com.android.systemui", "com.android.phone",
            "com.android.server.telecom", "com.android.incallui", "com.android.emergency",
            "com.google.android.apps.safetyhub")
        c.getSystemService(TelecomManager::class.java).defaultDialerPackage?.let { set += it }
        camera(c)?.let { set += it }
        c.getSystemService(InputMethodManager::class.java).enabledInputMethodList.forEach { set += it.packageName }
        return set
    }
}
