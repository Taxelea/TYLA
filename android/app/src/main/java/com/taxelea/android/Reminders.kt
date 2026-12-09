package com.taxelea.android

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import org.json.JSONObject
import java.time.*
import com.taxelea.core.ReminderTiming

/** Wall-clock reminders in Asia/Kolkata; no network or background polling. */
object Reminders {
    private const val PREFS = "taxelea_reminders_v2"
    private const val CHANNEL = "study_reminders_v2"
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun all(c: Context): List<JSONObject> = prefs(c).all.values.mapNotNull { runCatching { JSONObject(it.toString()) }.getOrNull() }.sortedBy { it.optString("time") }
    fun allowed(c: Context): Boolean = (Build.VERSION.SDK_INT < 33 || c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) && c.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    private fun intent(c: Context, id: Int): PendingIntent = PendingIntent.getBroadcast(c, id, Intent(c, ReminderReceiver::class.java).putExtra("id", id), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun cancel(c: Context,id: Int) { c.getSystemService(AlarmManager::class.java).cancel(intent(c,id)) }
    fun next(r: JSONObject, after: Instant): Instant? = ReminderTiming.next(LocalDate.parse(r.getString("date")),LocalTime.parse(r.getString("time")),r.getString("repeat"),after,zone)
    private fun schedule(c: Context,r: JSONObject) {
        val id=r.getInt("id"); cancel(c,id)
        if (!r.getBoolean("enabled")) return
        val target=next(r,Instant.now()) ?: return
        // Inexact by design: no exact-alarm special access required. Android may delay delivery.
        c.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,target.toEpochMilli(),intent(c,id))
    }
    fun save(c: Context,r: JSONObject) {
        val id=r.getInt("id"); require(id>=100 && r.getString("title").trim().length in 1..100 && r.getString("body").length<=500)
        require(r.getString("repeat") in listOf("ONCE","DAILY","WEEKLY")); require(r.getString("type") in listOf("LECTURE","PRACTICE","REVISION","MOCK","STREAK","FOCUS","GOAL","CUSTOM","ANALYSIS"))
        require(!r.getBoolean("enabled") || next(r,Instant.now()) != null) { "Choose a future time for a one-time reminder" }
        check(prefs(c).edit().putString(id.toString(),r.toString()).commit()); schedule(c,r)
    }
    fun delete(c: Context,id: Int) { cancel(c,id); check(prefs(c).edit().remove(id.toString()).commit()); c.getSystemService(NotificationManager::class.java).cancel(id) }
    fun reschedule(c: Context) { all(c).forEach { runCatching { schedule(c,it) } } }
    private fun notify(c: Context,id: Int,title: String,body: String) {
        if (!allowed(c)) return
        val nm=c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL,"Study reminders",NotificationManager.IMPORTANCE_HIGH).apply { description="TAXELEA timetable and custom reminders" })
        val launch=c.packageManager.getLaunchIntentForPackage(c.packageName) ?: return
        val open=PendingIntent.getActivity(c,id,launch,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        nm.notify(id,Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_study_notification).setContentTitle(title).setContentText(body).setStyle(Notification.BigTextStyle().bigText(body)).setContentIntent(open).setAutoCancel(true).build())
    }
    fun test(c: Context) { check(allowed(c)) { "Enable notifications in Android settings" }; notify(c,99,"TAXELEA","Your study reminders are ready.") }
    fun fire(c: Context,id: Int) {
        val raw=prefs(c).getString(id.toString(),null) ?: return
        val r=JSONObject(raw); if (!r.getBoolean("enabled")) return
        notify(c,id,r.getString("title"),r.getString("body"))
        if (r.getString("repeat")=="ONCE") { r.put("enabled",false); prefs(c).edit().putString(id.toString(),r.toString()).commit() } else schedule(c,r)
    }
}
class ReminderReceiver: BroadcastReceiver() { override fun onReceive(context: Context,intent: Intent) { if(intent.hasExtra("id")) Reminders.fire(context,intent.getIntExtra("id",-1)) } }
class ReminderRestoreReceiver: BroadcastReceiver() { override fun onReceive(context: Context,intent: Intent) { if(intent.action in listOf(Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED)) Reminders.reschedule(context) } }
