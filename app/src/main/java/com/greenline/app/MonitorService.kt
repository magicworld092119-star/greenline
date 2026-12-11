package com.greenline.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager

class MonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var prefs: SharedPreferences
    private lateinit var usm: UsageStatsManager
    private lateinit var overlay: LineOverlay
    private lateinit var wm: WindowManager
    private var overlayAdded = false

    private var useSec = 0.0
    private var offSec = 0.0
    private var level = 0
    private var levelAtOff = 0
    private var screenOn = true
    private var currentPkg: String? = null
    private var lastEventTime = 0L
    private var lastTick = 0L
    private var tickCount = 0

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_SCREEN_OFF) {
                screenOn = false
                offSec = 0.0
                levelAtOff = level
            } else if (i.action == Intent.ACTION_SCREEN_ON) {
                screenOn = true
            }
        }
    }

    private val ticker = object : Runnable {
        override fun run() {
            tick()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(Config.PREFS, MODE_PRIVATE)
        usm = getSystemService(USAGE_STATS_SERVICE) as UsageStatsManager
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        useSec = prefs.getFloat("useSec", 0f).toDouble()
        level = prefs.getInt("level", 0)
        screenOn = (getSystemService(POWER_SERVICE) as PowerManager).isInteractive
        overlay = LineOverlay(this)
        addOverlay()
        registerReceiver(screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        })
        lastTick = SystemClock.elapsedRealtime()
        handler.postDelayed(ticker, 1000)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel("gl", "Green Line", NotificationManager.IMPORTANCE_MIN)
        )
        val n: Notification = Notification.Builder(this, "gl")
            .setContentTitle("Green Line is running")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, n)
        }
        return START_STICKY
    }

    private fun addOverlay() {
        if (!Settings.canDrawOverlays(this)) return
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        try {
            wm.addView(overlay, lp)
            overlayAdded = true
        } catch (e: Exception) {
            overlayAdded = false
        }
    }

    private fun refreshForeground() {
        val now = System.currentTimeMillis()
        if (lastEventTime == 0L) lastEventTime = now - 3_600_000
        val events = usm.queryEvents(lastEventTime, now)
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> currentPkg = e.packageName
                UsageEvents.Event.MOVE_TO_BACKGROUND ->
                    if (e.packageName == currentPkg) currentPkg = null
            }
        }
        lastEventTime = now
    }

    private fun tick() {
        val testMode = prefs.getBoolean("test", true)
        val speed = if (testMode) 60.0 else 1.0   // test mode: 1 second = 1 minute
        val nowRt = SystemClock.elapsedRealtime()
        val dt = (nowRt - lastTick) / 1000.0 * speed
        lastTick = nowRt

        if (screenOn) {
            refreshForeground()
            val pkg = currentPkg
            val tracked = pkg != null &&
                (pkg in Config.SOCIAL || (testMode && pkg == Config.TEST_APP))
            if (tracked) {
                useSec += dt
                level = (useSec / Config.USE_STEP_SEC).toInt().coerceAtMost(3)
            }
        } else {
            offSec += dt
            if (offSec >= 2 * Config.OFF_STEP_SEC) {
                level = 0
                useSec = 0.0
            } else if (offSec >= Config.OFF_STEP_SEC) {
                level = (levelAtOff - 1).coerceAtLeast(0)
                useSec = level * Config.USE_STEP_SEC
            }
        }

        if (overlayAdded) overlay.setLevel(if (screenOn) level else 0)

        tickCount++
        if (tickCount % 10 == 0) save()
    }

    private fun save() {
        prefs.edit().putFloat("useSec", useSec.toFloat()).putInt("level", level).apply()
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        try { unregisterReceiver(screenReceiver) } catch (_: Exception) {}
        if (overlayAdded) try { wm.removeView(overlay) } catch (_: Exception) {}
        save()
        super.onDestroy()
    }
}
