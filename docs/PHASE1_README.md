# TAXELEA — Phase 1 / v0.1

Android-first study operating system. This source package contains a tested, pure Kotlin focus state machine, an **unbuilt** native Android proof of concept, and an **unbuilt** Spring Boot/PostgreSQL development API. It is not a release APK and does not yet include Flutter or automated sync.

## Run the verified domain tests
Prerequisites: JDK 21 (or compatible JDK) and Kotlin CLI (`kotlinc`).

```bash
./scripts/test-core.sh
```

## Android proof of concept
Open `android/` in Android Studio. Install Android SDK 35 and use JDK 17 or compatible Android Studio JDK and Gradle 8.11.1. No Gradle wrapper is bundled; let Android Studio configure Gradle or install the compatible version. Build `app` and run on an Android 10+ test phone. Grant Usage Access and notification permission from the UI; choose installed apps (e.g. Testbook, Discord and teacher apps), start a session and open approved apps. Open an unapproved app to test interruption, return and restart. Check session history. The native activity is temporary; the Flutter bridge is a later phase.

The service polls usage events approximately every 750 ms, uses elapsed realtime, stops on unapproved app activity, screen off, revoked permission or detected monitoring gap, and stores terminal sessions locally. Detection is best effort: event delivery delays, multi-window, OEM restrictions, force stop, and background execution limitations may make timing imprecise or miss switches. Process death discards the active unverified session; completed records remain. The demo does **not** impose OS-level locks. Strong restriction requires authorized device-owner provisioning and a DPC implementation (Phase 3). Never block emergency access. The special-use foreground-service declaration requires review before Play Store distribution.

## Local backend scaffold
Prerequisites: JDK 21, Maven 3.9+, Docker Compose.

```bash
docker compose up -d --wait postgres
cd backend
mvn spring-boot:run
```

The dev-only server and database bind to loopback; there is no authentication or per-user data isolation yet. Never expose this service publicly. Default credentials are development only. Flyway creates `focus_sessions` on startup. The Android app does not call this API yet; manually test with:

```bash
curl -i http://127.0.0.1:8080/api/v1/focus/sessions \
  -H 'Content-Type: application/json' \
  -d '{"id":"aa61e3bd-3909-4b98-b025-669ca1723fd7","startedAtMs":1760000000000,"endedAtMs":1760000060000,"durationMs":60000,"status":"COMPLETED","reason":"MANUAL_STOP"}'
curl http://127.0.0.1:8080/api/v1/focus/sessions
curl http://127.0.0.1:8080/api/v1/focus/statistics
```

Identical session IDs are idempotent; conflicting payloads return 409. The API accepts finalized local session records, not proof of verified study. A 7-day maximum session is a development guardrail; the Android prototype does not enforce that limit yet. Authentication, user isolation, timezone reports and offline sync must precede production use.

## Phase gates
See `docs/ROADMAP.md` and `docs/DEVICE_TESTS.md`. No Android SDK, Gradle, Maven or Docker runtime validation was available in the creation environment; only pure Kotlin tests were executed. Dependencies are pinned starter versions, not an assertion that they are the newest or production-secure.

Official references: [UsageStatsManager](https://developer.android.com/reference/android/app/usage/UsageStatsManager), [UsageEvents.Event](https://developer.android.com/reference/android/app/usage/UsageEvents.Event), [Lock Task Mode](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode).
