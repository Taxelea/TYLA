# Managed-device lockdown: test-only setup and recovery

Use an authorized spare phone or emulator, not your primary device. Android device-owner provisioning can require a clean/factory-reset device; **do not erase a device just to try this feature**. Back up any data first. The ordinary personal-phone mode needs no device owner and is the recommended initial test.

For an already prepared, disposable Android test emulator, build/install the debug app from Android Studio. Confirm that no incompatible owner, accounts or provisioning exist. Android's device-policy command can provision a test device owner:

```sh
adb shell dpm set-device-owner com.taxelea.android/.StudyAdminReceiver
```

If the command fails, stop; do not bypass the device's existing management or security. The application does not automatically provision a device owner. After successful provisioning, grant Usage Access and notification permission, select installed study apps and enable the opt-in managed-device checkbox.

During a session TAXELEA uses Android Lock Task Mode (`setLockTaskPackages`, `startLockTask`, and `ActivityOptions.setLockTaskEnabled`). The DPC stores the original lock-task packages/features, enables the power menu and requests notifications/home support where Android permits, and attempts to restore the original configuration on session end. It does not disable telephony or other device functions, but the OS restrictions may still affect how emergency functions can be reached. Validate emergency access, notification access, navigation back from each approved app and exit on the exact target device **before any regular use**. Do not place test calls to emergency services unless an authorized test arrangement exists.

Recovery: return to TAXELEA via the session notification or normal navigation; press End session or Safe exit / restore device policy. If monitoring was killed, reopening TAXELEA attempts restoration without crediting unverified time. If this fails on a test emulator, use Android Studio Device Manager to restore the pre-test snapshot or wipe that disposable emulator; this destroys emulator data. Keep a recovery route available before entering lockdown. Do not deploy managed mode on a personal phone with untested recovery or depend on notification delivery as the sole exit path. No production device-owner removal workflow is included. A managed restriction prevents some launches before UsageStats sees them, so an attempted blocked launch need not stop the timer; observed unauthorized foreground activity still terminates it.

Reference: https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode
