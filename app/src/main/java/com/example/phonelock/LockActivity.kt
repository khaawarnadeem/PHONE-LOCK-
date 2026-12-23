package com.example.phonelock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class LockActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var time: TextView
    private val tick = object : Runnable {
        override fun run() {
            val s = (Lock.remaining(this@LockActivity) + 999) / 1000
            if (s == 0L) { finish(); return }
            time.text = "Locked: %d:%02d:%02d left".format(s / 3600, s / 60 % 60, s % 60)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 120, 48, 48) }
        time = TextView(this).apply { textSize = 24f }
        box.addView(time)
        fun button(label: String, intent: Intent?) {
            if (intent == null) return
            box.addView(Button(this).apply {
                text = label
                setOnClickListener { runCatching { startActivity(intent) } }
            })
        }
        button("Phone", Intent(Intent.ACTION_DIAL))
        button("Camera", Lock.camera(this)?.let { packageManager.getLaunchIntentForPackage(it) })
        for (app in Lock.chosen(this)) {
            val intent = packageManager.getLaunchIntentForPackage(app) ?: continue
            val name = packageManager.getApplicationLabel(packageManager.getApplicationInfo(app, 0))
            button(name.toString(), intent)
        }
        setContentView(ScrollView(this).apply { addView(box) })
    }

    override fun onResume() { super.onResume(); tick.run() }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }
}
