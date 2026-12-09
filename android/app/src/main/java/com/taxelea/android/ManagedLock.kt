package com.taxelea.android

import android.app.Activity
import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

class StudyAdminReceiver : DeviceAdminReceiver()

/** Opt-in, reversible device-owner policy. Never provision ownership programmatically. */
object ManagedLock {
    private fun dpm(c: Context) = c.getSystemService(DevicePolicyManager::class.java)
    private fun admin(c: Context) = ComponentName(c, StudyAdminReceiver::class.java)
    private fun prefs(c: Context) = c.getSharedPreferences("managed_lock", Context.MODE_PRIVATE)
    fun available(c: Context) = dpm(c).isDeviceOwnerApp(c.packageName)
    fun active(c: Context) = prefs(c).getBoolean("restore_pending", false)
    fun enter(a: Activity, allowed: Set<String>) {
        check(available(a)) { "Dedicated device must be provisioned first" }
        check(!active(a)) { "Restore previous policy first" }
        check(a.getSystemService(ActivityManager::class.java).lockTaskModeState == ActivityManager.LOCK_TASK_MODE_NONE)
        val manager = dpm(a); val component = admin(a)
        val old = manager.getLockTaskPackages(component).toSet()
        val features = manager.getLockTaskFeatures(component)
        check(prefs(a).edit().putStringSet("previous_packages",old).putInt("previous_features",features).putBoolean("restore_pending",true).commit())
        try {
            manager.setLockTaskPackages(component, (allowed+a.packageName).toTypedArray())
            // Keep power menu and notifications available where supported. No disabling emergency functions.
            manager.setLockTaskFeatures(component, DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS or DevicePolicyManager.LOCK_TASK_FEATURE_HOME or DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS)
            check(manager.isLockTaskPermitted(a.packageName))
            a.startLockTask()
            check(a.getSystemService(ActivityManager::class.java).lockTaskModeState == ActivityManager.LOCK_TASK_MODE_LOCKED)
        } catch (e: Exception) { release(a); throw e }
    }
    fun launch(a: Activity, intent: Intent, pkg: String) {
        if (active(a)) {
            check(dpm(a).isLockTaskPermitted(pkg))
            val options = ActivityOptions.makeBasic().apply { setLockTaskEnabled(true) }
            a.startActivity(intent, options.toBundle())
        } else a.startActivity(intent)
    }
    /** Remove current allowlist first to exit lock task, then restore the previous policy. */
    fun release(c: Context): Boolean {
        if (!active(c)) return true
        if (!available(c)) return false
        return try {
            val manager=dpm(c); val component=admin(c)
            manager.setLockTaskPackages(component, emptyArray())
            manager.setLockTaskFeatures(component, prefs(c).getInt("previous_features",0))
            manager.setLockTaskPackages(component, prefs(c).getStringSet("previous_packages",emptySet())!!.toTypedArray())
            prefs(c).edit().clear().commit()
        } catch (_: Exception) { false }
    }
}
