# Phase 3 acceptance gates

## Executed
- Pure Kotlin state machine + app ledger: 20/20 checks. See CORE_TEST_RESULTS.txt.
- Android manifest and device-admin XML parsed successfully.

## Pending (native build and Android device required)
1. Build debug APK on SDK 35. Install on Android 10 and Android 15+ devices/emulators.
2. Grant permissions and select actual installed Discord, Testbook and teacher apps. Confirm package identity, approve/unapprove, refresh after uninstall, launch approved apps only.
3. Start focus, open approved apps, check time continues. Switch to unauthorized app; verify stop, notification and interruption dialog. Verify return never resumes and restart creates a new ID.
4. Check immutable allowlist during running and starting states. Rotate screen and test repeated rapid taps.
5. Compare app-duration sum with total finalized duration, switch repeatedly, stop manually, and inspect previous-phase records. Test clock changes, screen lock, permission revocation, app process death, split-screen, home/recents, and delayed usage events. Record OEM-specific inaccuracies.
6. On an authorized disposable device with working recovery: provision owner, select apps, test explicit consent, lock-task entry, denied apps, approved app navigation, safe exit from both launcher and notification, and restoration of prior device policy after manual stop/interruption/reopen. Confirm emergency functionality and power/recovery route. If blocked launches produce no UsageEvents, confirm documentation rather than asserting timer stopped.
7. Test failure paths: permission denied, notification channel disabled, owner absent, force-stop, reboot, service start rejected, policy restore failure. Do not release managed mode until exits are reliable.
8. Run Phase 2 Maven integration tests with Docker; no backend changes to contract in Phase 3. App breakdown is not uploaded yet.

All native and backend runtime gates are pending; no signed or debug APK is included.
