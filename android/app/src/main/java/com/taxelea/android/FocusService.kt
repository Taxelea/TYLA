package com.taxelea.android

import android.app.*
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.*
import android.os.*
import com.taxelea.core.*
import org.json.JSONObject

fun Context.hasUsageAccess(): Boolean {
    val manager = getSystemService(AppOpsManager::class.java)
    return manager.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
}

class FocusService : Service() {
    companion object {
        const val START = "com.taxelea.START"
        const val STOP = "com.taxelea.STOP"
        @Volatile var current: Session? = null; private set
        @Volatile var currentOwner: String? = null; private set
    }
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var engine: FocusEngine
    private lateinit var ledger: AppTimeLedger
    private var blockedPackage: String? = null
    private var sessionOwner: String? = null
    private var cursor = 0L
    private var lastCheck = 0L
    private val prefs by lazy { getSharedPreferences("focus", MODE_PRIVATE) }
    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { if (engine.session?.status == Status.RUNNING) finish("SCREEN_OFF", lastCheck) }
    }
    private val poll = object : Runnable {
        override fun run() { if (engine.session?.status == Status.RUNNING) { inspect(); if (engine.session?.status == Status.RUNNING) handler.postDelayed(this, 750) } }
    }
    override fun onCreate() {
        super.onCreate(); engine = FocusEngine(packageName)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(screen, IntentFilter(Intent.ACTION_SCREEN_OFF), RECEIVER_NOT_EXPORTED)
        else registerReceiver(screen, IntentFilter(Intent.ACTION_SCREEN_OFF))
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("focus", "Study session", NotificationManager.IMPORTANCE_LOW))
    }
    override fun onBind(intent: Intent?) = null
    private fun notice(text: String, running: Boolean): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val stop = PendingIntent.getService(this, 1, Intent(this, FocusService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        val b = Notification.Builder(this, "focus").setSmallIcon(R.drawable.ic_study_notification).setContentTitle("TAXELEA Focus").setContentText(text).setContentIntent(open).setOngoing(running)
        if (running) b.addAction(Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), "End", stop).build())
        return b.build()
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) { if (engine.session?.status == Status.RUNNING) { inspect(); if (engine.session?.status == Status.RUNNING) finish(null, lastCheck) } else { ManagedLock.release(this); stopSelf() }; return START_NOT_STICKY }
        if (intent?.action != START) { if (engine.session?.status != Status.RUNNING) { ManagedLock.release(this); stopSelf() }; return START_NOT_STICKY }
        if (engine.session?.status == Status.RUNNING) return START_NOT_STICKY
        startForeground(1, notice("Monitoring approved apps", true))
        if (!hasUsageAccess() || !getSystemService(PowerManager::class.java).isInteractive) { ManagedLock.release(this); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return START_NOT_STICKY }
        val approved = intent.getStringArrayListExtra("allowed")?.toSet() ?: emptySet()
        cursor = System.currentTimeMillis(); lastCheck = SystemClock.elapsedRealtime()
        current = engine.start(approved, cursor, lastCheck)
        ledger = AppTimeLedger(packageName, lastCheck, current!!.allowed)
        blockedPackage = null
        sessionOwner = intent.getStringExtra("owner")
        currentOwner = sessionOwner
        prefs.edit().putBoolean("running", true).commit()
        handler.post(poll)
        return START_NOT_STICKY
    }
    private fun inspect() {
        if (!hasUsageAccess()) { finish("PERMISSION_REVOKED", lastCheck); return }
        if (!getSystemService(PowerManager::class.java).isInteractive) { finish("SCREEN_OFF", lastCheck); return }
        val now = System.currentTimeMillis(); val tick = SystemClock.elapsedRealtime()
        // Clock changes and long monitoring gaps cannot safely earn time.
        if (now < cursor || kotlin.math.abs((now-cursor)-(tick-lastCheck)) > 3000 || tick-lastCheck > 5000) { finish("MONITORING_GAP", lastCheck); return }
        val events = try { getSystemService(UsageStatsManager::class.java).queryEvents(cursor, now) } catch (_: Exception) { null }
        if (events == null) { finish("MONITORING_UNAVAILABLE", lastCheck); return }
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                val eventTick = (tick - (now-e.timeStamp)).coerceIn(lastCheck, tick)
                if (e.packageName !in engine.session!!.allowed) {
                    blockedPackage = e.packageName
                    finish("UNAPPROVED_APP", eventTick); return
                }
                ledger.switchTo(e.packageName, eventTick)
            }
        }
        cursor = now; lastCheck = tick
    }
    private fun finish(reason: String?, tick: Long) {
        if (engine.session?.status != Status.RUNNING) return
        val s = (if (reason == null) engine.complete(tick) else engine.interrupt(tick, reason)) ?: return
        current = s
        val record = JSONObject().put("id", s.id).put("startedAtMs", s.startedAtMs).put("endedAtMs", s.endedAtMs).put("durationMs", s.elapsedMs).put("status", s.status.name).put("reason", s.reason)
        record.put("owner", sessionOwner ?: JSONObject.NULL)
        record.put("appDurationsMs", JSONObject(ledger.finish(tick))).put("blockedPackage", blockedPackage ?: JSONObject.NULL)
        prefs.edit().putString("session_${s.id}", record.toString()).putBoolean("running", false).commit()
        handler.removeCallbacks(poll); val restored = ManagedLock.release(this); stopForeground(STOP_FOREGROUND_REMOVE)
        try { getSystemService(NotificationManager::class.java).notify(2, notice(if (!restored) "Device policy recovery required. Return to TAXELEA." else if (reason == null) "Session saved" else "Session interrupted${blockedPackage?.let { " by $it" } ?: ""}. Restart manually.", false)) } catch (_: SecurityException) {}
        stopSelf()
    }
    override fun onDestroy() {
        if (engine.session?.status == Status.RUNNING) finish("SERVICE_STOPPED", lastCheck)
        handler.removeCallbacks(poll); unregisterReceiver(screen); super.onDestroy()
    }
}
