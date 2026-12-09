package com.taxelea.android

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.*
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import com.taxelea.core.Status
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var body: LinearLayout
    private lateinit var timer: TextView
    private lateinit var status: TextView
    private lateinit var start: Button
    private lateinit var managed: CheckBox
    private lateinit var workspace: LinearLayout
    private lateinit var appList: LinearLayout
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("focus", MODE_PRIVATE) }
    private val approved by lazy { prefs.getStringSet("approved", setOf("com.discord"))!!.toMutableSet() }
    private data class StudyApp(val pkg: String, val label: String)
    private var apps = emptyList<StudyApp>()
    private val checkboxes = mutableListOf<CheckBox>()
    private var pendingUntil = 0L
    private var shownViolation: String? = null
    private val update = object : Runnable { override fun run() { refresh(); handler.postDelayed(this, 300) } }
    private fun running() = FocusService.current?.status == Status.RUNNING
    private fun busy() = running() || SystemClock.elapsedRealtime() < pendingUntil
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (prefs.getBoolean("running", false) && FocusService.current == null) prefs.edit().putBoolean("running",false).putBoolean("lost",true).apply()
        if (!running() && savedInstanceState == null) ManagedLock.release(this)
        body = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(24,30,24,30); setBackgroundColor(Color.rgb(16,12,28)) }
        setContentView(ScrollView(this).apply { addView(body) })
        text("TAXELEA.", 28, true); text("STUDY WORKSPACE  /  STRICT FOCUS",12,true)
        timer = text("00:00:00",42,true).apply { gravity=Gravity.CENTER }
        status = text("",14)
        button("Grant usage access") { if (!busy() && !ManagedLock.active(this)) startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) button("Enable session notifications") { if (!busy()) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),1) }
        managed = CheckBox(this).apply { text="Dedicated-device lockdown (managed devices only)"; setTextColor(Color.WHITE); isChecked=false; body.addView(this) }
        text("Personal phone: detects app switching and ends the timer. Managed mode: Android restricts non-allowlisted tasks. Use only on a consented test device with a verified recovery path.",12)
        start = button("Start focus session") {
            if (running()) endSession()
            else if (!busy()) {
                if (managed.isChecked) AlertDialog.Builder(this).setTitle("Enable managed lockdown?").setMessage("Only approved apps will be accessible. Use the End session notification or return to TAXELEA to exit. Test emergency access first. Do not enable on your primary phone.").setNegativeButton("Cancel",null).setPositiveButton("Start") { _,_ -> begin(true) }.show()
                else begin(false)
            }
        }
        button("Safe exit / restore device policy") {
            if (busy()) { endSession(); pendingUntil=0 } else if (ManagedLock.release(this)) { pendingUntil=0; toast("Device policy restored") } else toast("Restore failed. Follow the recovery instructions.")
        }
        text("APPROVED STUDY APPS",15,true)
        workspace = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; body.addView(this) }
        text("MANAGE INSTALLED APPS",15,true)
        text("Choose Testbook, Discord, teacher apps and other study tools. Changes are disabled during focus.",12)
        appList = LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; body.addView(this) }
        button("Refresh installed apps") { if (!busy()) loadApps() }
        text("SESSION HISTORY & APP TIME",15,true)
        button("Show saved sessions") { showHistory() }
        button("Show app-wise study time") { showAppTime() }
        text("Study time is estimated foreground activity, not proof of learning. App contents and third-party scores are not accessed.",12)
        loadApps()
    }
    private fun begin(lock: Boolean) {
        if (busy()) return
        if (!hasUsageAccess()) { toast("Grant Usage Access first"); return }
        if (lock && Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) { toast("Enable notifications for a safe exit first"); return }
        if (lock && !getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled()) { toast("Enable notifications for a safe exit first"); return }
        if (ManagedLock.active(this)) { toast("Restore the previous device policy first"); return }
        try {
            if (lock) ManagedLock.enter(this, approved)
            pendingUntil=SystemClock.elapsedRealtime()+3000
            prefs.edit().putBoolean("lost",false).apply()
            startForegroundService(Intent(this,FocusService::class.java).setAction(FocusService.START).putStringArrayListExtra("allowed",ArrayList(approved)).putExtra("owner",prefs.getString("mobile_owner",null)))
            refresh()
        } catch (_: Exception) { pendingUntil=0; ManagedLock.release(this); toast("Could not start focus session. Check permissions and device policy.") }
    }
    private fun endSession() {
        try { startService(Intent(this,FocusService::class.java).setAction(FocusService.STOP)) }
        catch (_: Exception) { ManagedLock.release(this); toast("Monitoring could not be stopped normally; check session state.") }
    }
    private fun loadApps() {
        val query=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps=packageManager.queryIntentActivities(query,0).filter{it.activityInfo.packageName!=packageName}.distinctBy{it.activityInfo.packageName}.map{StudyApp(it.activityInfo.packageName,it.loadLabel(packageManager).toString())}.sortedBy{it.label.lowercase()}
        appList.removeAllViews(); checkboxes.clear()
        for (a in apps) {
            val cb=CheckBox(this).apply { text="${a.label}\n${a.pkg}"; setTextColor(Color.WHITE); isChecked=a.pkg in approved; isEnabled=!busy(); setOnCheckedChangeListener { _,checked ->
                if (!busy()) { if(checked) approved.add(a.pkg) else approved.remove(a.pkg); prefs.edit().putStringSet("approved",approved.toSet()).apply(); renderWorkspace() }
            } }
            checkboxes.add(cb); appList.addView(cb)
        }
        renderWorkspace()
    }
    private fun renderWorkspace() {
        workspace.removeAllViews()
        val list=apps.filter{it.pkg in approved}
        if (list.isEmpty()) workspace.addView(TextView(this).apply { text="No approved installed apps. Choose study apps below."; setTextColor(Color.LTGRAY) })
        for (a in list) workspace.addView(Button(this).apply { text="Open ${a.label}"; setOnClickListener {
            if (SystemClock.elapsedRealtime()<pendingUntil && !running()) { toast("Wait for monitoring to start"); return@setOnClickListener }
            if (a.pkg !in approved || (running() && a.pkg !in FocusService.current!!.allowed)) { toast("Application is restricted"); return@setOnClickListener }
            val launch=packageManager.getLaunchIntentForPackage(a.pkg)
            if(launch==null) toast("Application cannot be opened") else try { ManagedLock.launch(this@MainActivity,launch,a.pkg) } catch (_: Exception) { toast("Application could not be opened in this mode") }
        } })
    }
    private fun history()=prefs.all.filterKeys{it.startsWith("session_")}.values.mapNotNull{runCatching{JSONObject(it.toString())}.getOrNull()}.filter { r -> prefs.getString("mobile_owner",null)?.let { r.optString("owner")==it } ?: r.isNull("owner") }.sortedByDescending{it.optLong("startedAtMs")}
    private fun label(pkg:String)=apps.find{it.pkg==pkg}?.label ?: if(pkg==packageName) "TAXELEA" else pkg
    private fun showHistory() { val h=history(); AlertDialog.Builder(this).setTitle("Saved sessions").setMessage(if(h.isEmpty()) "No completed sessions" else h.take(30).joinToString("\n\n") { "${it.optString("status")} · ${format(it.optLong("durationMs"))}\n${it.optString("reason")}" }).setPositiveButton("Close",null).show() }
    private fun showAppTime() {
        val totals=mutableMapOf<String,Long>(); var unassigned=0L
        history().forEach { r -> val a=r.optJSONObject("appDurationsMs"); if(a==null) unassigned+=r.optLong("durationMs") else a.keys().forEach { k -> totals[k]=(totals[k]?:0)+a.optLong(k) } }
        val lines=totals.entries.sortedByDescending{it.value}.map{"${label(it.key)} · ${format(it.value)}"}.toMutableList()
        if(unassigned>0) lines.add("Older sessions (unassigned) · ${format(unassigned)}")
        AlertDialog.Builder(this).setTitle("All-time app usage").setMessage(if(lines.isEmpty()) "No saved app time" else lines.joinToString("\n")).setPositiveButton("Close",null).show()
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_LONG).show()
    private fun text(s:String,size:Int,green:Boolean=false)=TextView(this).apply { text=s; textSize=size.toFloat(); setTextColor(if(green) Color.rgb(74,222,128) else Color.WHITE); setPadding(0,12,0,12); body.addView(this) }
    private fun button(s:String,action:()->Unit)=Button(this).apply { text=s; setOnClickListener{action()}; body.addView(this) }
    private fun format(ms:Long):String { val s=ms/1000; return "%02d:%02d:%02d".format(s/3600,s/60%60,s%60) }
    private fun refresh(){
        val s=FocusService.current?.takeIf { FocusService.currentOwner == prefs.getString("mobile_owner",null) }; val running=running(); if(running) pendingUntil=0
        timer.text=format(if(running) (SystemClock.elapsedRealtime()-s!!.startTickMs).coerceAtLeast(0) else s?.elapsedMs?:0)
        status.text=when { running->"Focus active · ${if(ManagedLock.active(this)) "managed lockdown" else "approved apps only"}"; busy()->"Starting monitoring…"; ManagedLock.active(this)->"Policy recovery needed — tap Safe exit"; s?.status==Status.INTERRUPTED->"Interrupted · ${s.reason} · restart required"; s?.status==Status.COMPLETED->"Session saved"; prefs.getBoolean("lost",false)->"Previous process ended; unverified session discarded"; else->if(hasUsageAccess()) "Ready to focus" else "Usage Access required" }
        start.text=if(running) "End session" else if(s?.status==Status.INTERRUPTED) "Restart focus session" else "Start focus session"
        start.isEnabled=running || !busy(); checkboxes.forEach{it.isEnabled=!busy()}; managed.isEnabled=!busy() && ManagedLock.available(this) && !ManagedLock.active(this)
        if(s?.status==Status.INTERRUPTED && s.reason=="UNAPPROVED_APP" && shownViolation!=s.id) {
            shownViolation=s.id
            val r=runCatching{JSONObject(prefs.getString("session_${s.id}","{}")!!)}.getOrNull()
            val pkg=r?.optString("blockedPackage") ?: "Unauthorized app"
            AlertDialog.Builder(this).setTitle("Stay disciplined.").setMessage("${label(pkg)} is outside your approved workspace.\nEarned time: ${format(s.elapsedMs)}\nYour session has ended. Restart manually.").setPositiveButton("Return to workspace",null).show()
        }
    }
    override fun onResume(){super.onResume();handler.post(update)}
    override fun onPause(){handler.removeCallbacks(update);super.onPause()}
}
