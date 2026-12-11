package com.greenline.app

import android.Manifest
import android.app.Activity
import android.app.AppOpsManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (20 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 2, pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "Green Line"
            textSize = 26f
        })
        root.addView(TextView(this).apply {
            text = "A green line grows on your screen as you scroll, and fades when you rest."
            setPadding(0, 0, 0, pad)
        })

        status = TextView(this).apply { setPadding(0, 0, 0, pad) }
        root.addView(status)

        root.addView(button("1. Allow usage access") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        })
        root.addView(button("2. Allow display over other apps") {
            startActivity(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
            )
        })
        root.addView(button("3. Turn off battery optimization") {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        })

        val prefs = getSharedPreferences(Config.PREFS, MODE_PRIVATE)
        root.addView(CheckBox(this).apply {
            text = "Test mode (1 second = 1 minute, also counts Chrome)"
            isChecked = prefs.getBoolean("test", true)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("test", on).apply() }
        })

        root.addView(button("Start") { start() })
        root.addView(button("Stop") {
            stopService(Intent(this, MonitorService::class.java))
            refresh()
        })
        root.addView(button("Reset timers") {
            stopService(Intent(this, MonitorService::class.java))
            prefs.edit().remove("useSec").remove("level").apply()
            Toast.makeText(this, "Timers reset", Toast.LENGTH_SHORT).show()
        })

        setContentView(ScrollView(this).apply { addView(root) })

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun button(label: String, onClick: () -> Unit): Button =
        Button(this).apply {
            text = label
            setOnClickListener { onClick() }
        }

    private fun hasUsageAccess(): Boolean {
        val ops = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun refresh() {
        status.text = "Usage access: " + (if (hasUsageAccess()) "allowed" else "needed") +
            "\nDisplay over other apps: " + (if (Settings.canDrawOverlays(this)) "allowed" else "needed")
    }

    private fun start() {
        if (!hasUsageAccess() || !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow steps 1 and 2 first", Toast.LENGTH_LONG).show()
            return
        }
        startForegroundService(Intent(this, MonitorService::class.java))
        Toast.makeText(this, "Running. Open Chrome or a social app.", Toast.LENGTH_LONG).show()
    }
}
