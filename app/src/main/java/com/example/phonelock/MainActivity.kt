package com.example.phonelock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var permission: Button

    private fun permissionOn() = Settings.Secure.getString(contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)?.contains("$packageName/") == true

    override fun onResume() {
        super.onResume()
        permission.text = if (permissionOn()) "Permission on" else "1. Turn on the blocking permission"
        status.text = "Service running: ${if (BlockService.instance != null) "YES" else "NO"}\n" +
            "Last app seen: ${BlockService.lastApp}\nLast error: ${BlockService.lastError}"
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 120, 48, 48) }
        fun label(s: String) = box.addView(TextView(this).apply { text = s })
        fun button(s: String, action: () -> Unit) =
            box.addView(Button(this).apply { text = s; setOnClickListener { action() } })

        val picks = mutableMapOf<String, CheckBox>()
        status = TextView(this)
        box.addView(status)
        permission = Button(this).apply {
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }
        box.addView(permission)
        label("Lock time in minutes (1 to 720):")
        val minutes = EditText(this).apply { inputType = InputType.TYPE_CLASS_NUMBER; setText("2") }
        box.addView(minutes)
        button("2. Start lock") {
            val m = minutes.text.toString().toLongOrNull()
            if (m == null || m !in 1L..720L) { toast("Enter 1 to 720 minutes"); return@button }
            val service = BlockService.instance
            if (!permissionOn() || service == null) { toast("Service not running. Turn the permission off and on"); return@button }
            if (Lock.remaining(this) > 0) { toast("Already locked"); return@button }
            Lock.saveChosen(this, picks.filterValues { it.isChecked }.keys)
            Lock.start(this, m * 60 * 1000L)
            service.lockNow()
        }
        label("Extra apps to allow (Phone and Camera are always open):")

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
