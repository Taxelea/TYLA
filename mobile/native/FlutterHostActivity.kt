package com.taxelea.android

import android.content.Intent
import android.app.Activity
import android.Manifest
import android.os.Build
import org.json.JSONArray
import android.os.SystemClock
import com.taxelea.core.Status
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel
import org.json.JSONObject
import java.util.UUID

class FlutterHostActivity : FlutterActivity() {
    private val prefs by lazy { getSharedPreferences("focus", MODE_PRIVATE) }
    private fun owner() = prefs.getString("mobile_owner", null)
    private fun busy() = FocusService.current?.status == Status.RUNNING || prefs.getBoolean("running", false)
    private fun ownedRecords() = prefs.all.filterKeys { it.startsWith("session_") }.values.mapNotNull {
        runCatching { JSONObject(it.toString()) }.getOrNull()
    }.filter { owner() != null && it.optString("owner") == owner() }
    private var backupResult: MethodChannel.Result? = null
    private var backupText: String? = null
    @Deprecated("Activity result API retained for Flutter host compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if (requestCode != 7401 && requestCode != 7402) return
        val reply=backupResult ?: return
        backupResult=null
        try {
            if(resultCode != Activity.RESULT_OK || data?.data == null) { reply.success(null); return }
            val uri=data.data!!
            if(requestCode==7401) { contentResolver.openOutputStream(uri,"wt")!!.bufferedWriter().use { it.write(backupText ?: error("No backup data")) }; reply.success(true) }
            else { val text=contentResolver.openInputStream(uri)!!.bufferedReader().use { reader ->
                val out=StringBuilder(); val buf=CharArray(8192); while(true) { val n=reader.read(buf); if(n<0)break; check(out.length+n<=10_000_000){"Backup exceeds 10 MB"};out.append(buf,0,n) };out.toString()
            }; reply.success(text) }
        } catch(e: Exception) { reply.error("BACKUP",e.message,null) } finally { backupText=null }
    }
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        Reminders.reschedule(this)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger,"com.taxelea/local").setMethodCallHandler { call,result ->
            try {
                when(call.method) {
                    "reminders" -> result.success(JSONArray(Reminders.all(this).map { it }).toString())
                    "saveReminder" -> { Reminders.save(this,JSONObject(call.argument<String>("json")!!));result.success(null) }
                    "deleteReminder" -> { Reminders.delete(this,call.argument<Int>("id")!!);result.success(null) }
                    "notificationsAllowed" -> result.success(Reminders.allowed(this))
                    "requestNotifications" -> { if(Build.VERSION.SDK_INT>=33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS),7403);result.success(null) }
                    "notificationSettings" -> { startActivity(Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,packageName));result.success(null) }
                    "testReminder" -> { Reminders.test(this);result.success(null) }
                    "exportBackup", "importBackup" -> {
                        check(backupResult==null){"A file picker is already open"}
                        val exporting=call.method=="exportBackup"
                        backupText=if(exporting)call.argument<String>("json")!! else null
                        val picker=Intent(if(exporting)Intent.ACTION_CREATE_DOCUMENT else Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json")
                        if(exporting)picker.putExtra(Intent.EXTRA_TITLE,"taxelea-backup.json")
                        backupResult=result
                        try { startActivityForResult(picker,if(exporting)7401 else 7402) } catch(e:Exception) {backupResult=null;backupText=null;throw e}
                    }
                    else -> result.notImplemented()
                }
            } catch(e:Exception) { result.error("LOCAL",e.message,null) }
        }
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger,"com.taxelea/focus").setMethodCallHandler { call, result ->
            try {
                when (call.method) {
                    "bind" -> {
                        val id = UUID.fromString(call.argument<String>("userId")!!).toString()
                        if (FocusService.current == null && prefs.getBoolean("running",false)) {
                            check(ManagedLock.release(this)) { "Restore device policy first" }
                            check(prefs.edit().putBoolean("running",false).putBoolean("lost",true).commit())
                        }
                        check(!busy() || owner() == id) { "Finish the previous focus session first" }
                        check(prefs.edit().putString("mobile_owner",id).commit()); result.success(null)
                    }
                    "unbind" -> { check(!busy()) { "End the focus session before signing out" }; check(prefs.edit().remove("mobile_owner").commit()); result.success(null) }
                    "openWorkspace" -> { check(owner()!=null) { "Sign in first" }; startActivity(Intent(this,MainActivity::class.java)); result.success(null) }
                    "state" -> {
                        val s=FocusService.current?.takeIf { FocusService.currentOwner == owner() }
                        val running=s?.status==Status.RUNNING
                        val mine=ownedRecords()
                        result.success(mapOf("running" to running,"usageAccess" to hasUsageAccess(),"durationMs" to (if(running) (SystemClock.elapsedRealtime()-s!!.startTickMs).coerceAtLeast(0) else s?.elapsedMs?:0L),"status" to (s?.status?.name?:"IDLE"),"pending" to mine.count{!prefs.getBoolean("uploaded_${owner()}_${it.optString("id")}",false)},"managedAvailable" to ManagedLock.available(this)))
                    }
                    "records" -> result.success(ownedRecords().filter{!prefs.getBoolean("uploaded_${owner()}_${it.optString("id")}",false)}.map { r ->
                        mapOf("id" to r.getString("id"),"startedAtMs" to r.getLong("startedAtMs"),"endedAtMs" to r.getLong("endedAtMs"),"durationMs" to r.getLong("durationMs"),"status" to r.getString("status"),"reason" to r.getString("reason"))
                    })
                    "markUploaded" -> { val id=call.argument<String>("id")!!; check(ownedRecords().any{it.optString("id")==id}); check(prefs.edit().putBoolean("uploaded_${owner()}_$id",true).commit()); result.success(null) }
                    else -> result.notImplemented()
                }
            } catch (e: Exception) { result.error("FOCUS", e.message ?: "Focus operation failed",null) }
        }
    }
}
