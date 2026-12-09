# TAXELEA v0.3 — Study Workspace & App Lock

Cumulative Phases 1–3 source. Android-first, with Kotlin focus monitoring, an Android launcher prototype, and authenticated Spring Boot/PostgreSQL backend from Phase 2. No APK yet; the native app and backend remain unbuilt in this environment.

## What's new

- Select installed apps by actual package identifier; the approved workspace launches only selected apps. Testbook and teacher apps are selected by their installed labels; no package IDs or provider APIs are assumed.
- Personal-phone mode stops the timer at a detected unauthorized foreground event. A notification and return-to-workspace dialog identify the interruption; other apps are not OS-locked in this mode.
- An optional device-owner-only Android Lock Task mode allowlists the approved packages and TAXELEA. It is disabled by default and requires explicit confirmation. Previous policy is saved and restoration is attempted at session end and when reopening after process death. No device-owner provisioning is performed automatically.
- Monotonic per-app time ledger; locally saved session records include `appDurationsMs` and `blockedPackage`. The workspace shows all-time app breakdown. Older sessions remain readable as unassigned time.
- Manual restart, unchanged Phase 2 authenticated API, 20 passing Kotlin checks.

## Build and run

Open `android/` in Android Studio, install Android SDK 35, use JDK 17 and compatible Gradle 8.11.1. No wrapper bundled. Build and run on Android 10+. Grant Usage Access and notifications. Select installed study apps, start a session, switch to an approved app, then switch to a non-approved app. Return to TAXELEA to check the interruption and app history.

```bash
./scripts/test-core.sh
```

See [Phase 2 backend setup](docs/PHASE2_README.md), [API](docs/API.md), [managed-device instructions](docs/MANAGED_DEVICE.md), [Phase 3 acceptance tests](docs/PHASE3_DEVICE_TESTS.md) and [roadmap](docs/ROADMAP.md).

## Important limitations

The Android SDK, Gradle, Maven and Docker are unavailable here. The Android and Spring Boot code has not been built; integration and actual-device tests remain pending. Usage events may be delayed or missed, including multi-window, OEM limitations and force-stop. App-wise time is a best-effort foreground estimate, not evidence of studying. Process death discards the unverified active session; previously finalized records remain. Managed lock must be tested on an expendable, authorized test device, including emergency access and safe exit before real use. A blocked launch may never generate a foreground event, so the timer cannot reliably detect every attempted violation in managed mode. Do not use this as an unattended kiosk or emergency-access replacement. App breakdown remains local: the Phase 2 backend upload DTO is unchanged; automatic synchronization and provider score imports are not implemented. No accessibility service, content scraping, credentials interception or hidden monitoring.
