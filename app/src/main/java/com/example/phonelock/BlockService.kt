package com.example.phonelock

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class BlockService : AccessibilityService() {
    companion object {
        var instance: BlockService? = null
        var lastApp = "none"
        var lastError = "none"
    }

    fun lockNow() {
        blocked = true
        handler.removeCallbacks(tick)
        tick.run()
    }

    private val handler = Handler(Looper.getMainLooper())
    private var cover: View? = null
    private var time: TextView? = null
    private var blocked = false

    private val windows get() = getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private val tick = object : Runnable {
        override fun run() {
            update()
            if (Lock.remaining(this@BlockService) > 0) handler.postDelayed(this, 1000)
        }
    }

    override fun onServiceConnected() {
        instance = this
        blocked = Lock.remaining(this) > 0
        tick.run()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        try {
            val app = event.packageName?.toString() ?: return
            lastApp = app
            if (Lock.remaining(this) == 0L) { blocked = false; hide(); return }
            // These pop up over other apps, so they don't change the state
            val keyboards = getSystemService(InputMethodManager::class.java)
                .enabledInputMethodList.map { it.packageName }
            if (app == packageName || app == "android" || app == "com.android.systemui" || app in keyboards) return
            val clocks = setOf("com.google.android.deskclock", "com.android.deskclock")
            blocked = app !in Lock.allowed(this) && app !in clocks
            handler.removeCallbacks(tick)
            tick.run()
        } catch (e: Exception) {
            failOpen(e)
        }
    }

    private fun update() {
        try {
            val inCall = getSystemService(AudioManager::class.java).mode != AudioManager.MODE_NORMAL
            val left = (Lock.remaining(this) + 999) / 1000
            if (left == 0L || !blocked || inCall) { hide(); return }
            if (cover == null) show()
            time?.text = "Locked: %d:%02d:%02d left".format(left / 3600, left / 60 % 60, left % 60)
        } catch (e: Exception) {
            failOpen(e)
        }
    }

    private fun show() {
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 160, 48, 48) }
        time = TextView(this).apply { textSize = 24f; setTextColor(Color.WHITE) }
        box.addView(time)
        fun button(label: String, intent: Intent?) {
            if (intent == null) return
            box.addView(Button(this).apply { text = label; setOnClickListener { open(intent) } })
        }
        button("Phone", Intent(Intent.ACTION_DIAL))
        button("Camera", Lock.camera(this)?.let { packageManager.getLaunchIntentForPackage(it) })
        for (app in Lock.chosen(this)) {
            val intent = packageManager.getLaunchIntentForPackage(app) ?: continue
            val name = packageManager.getApplicationLabel(packageManager.getApplicationInfo(app, 0))
            button(name.toString(), intent)
        }
        val view = ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(box) }
        windows.addView(view, WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE))
        cover = view
    }

    private fun open(intent: Intent) {
        blocked = false
        hide()
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            blocked = true
            update()
        }
    }

    private fun hide() {
        cover?.let { runCatching { windows.removeView(it) } }
        cover = null
    }

    private fun failOpen(e: Exception) {
        lastError = e.toString()
        Lock.clear(this)
        hide()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        handler.removeCallbacks(tick)
        hide()
        super.onDestroy()
    }
}
