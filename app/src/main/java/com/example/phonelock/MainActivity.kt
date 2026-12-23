package com.example.phonelock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 120, 48, 48) }
        fun button(label: String, action: () -> Unit) =
            box.addView(Button(this).apply { text = label; setOnClickListener { action() } })

        val picks = mutableMapOf<String, CheckBox>()
        button("1. Turn on the blocking permission") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        button("2. Start 10 minute test lock") {
            val on = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?.contains("$packageName/") == true
            if (!on) { toast("Turn on the permission first"); return@button }
            if (Lock.remaining(this) > 0) { toast("Already locked"); return@button }
            Lock.saveChosen(this, picks.filterValues { it.isChecked }.keys)
            Lock.start(this, 10 * 60 * 1000L)
            startActivity(Intent(this, LockActivity::class.java))
        }
        box.addView(TextView(this).apply { text = "Extra apps to allow (Phone and Camera are always open):" })

        val saved = Lock.chosen(this)
        packageManager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
            .forEach { (pkg, name) ->
                val check = CheckBox(this).apply { text = name; isChecked = pkg in saved }
                picks[pkg] = check
                box.addView(check)
            }
        setContentView(ScrollView(this).apply { addView(box) })
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
