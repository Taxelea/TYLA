# TAXELEA — Phase 2 / v0.2

Android-first study operating system. This source package contains a tested, pure Kotlin focus state machine, an **unbuilt** native Android proof of concept, and an **unbuilt** authenticated Spring Boot/PostgreSQL development API. It is not a release APK and does not yet include Flutter or automated sync.

## Run the verified domain tests
Prerequisites: JDK 21 (or compatible JDK) and Kotlin CLI (`kotlinc`).

```bash
./scripts/test-core.sh
```

## Android proof of concept
Open `android/` in Android Studio. Install Android SDK 35 and use JDK 17 or compatible Android Studio JDK and Gradle 8.11.1. No Gradle wrapper is bundled; let Android Studio configure Gradle or install the compatible version. Build `app` and run on an Android 10+ test phone. Grant Usage Access and notification permission from the UI; choose installed apps (e.g. Testbook, Discord and teacher apps), start a session and open approved apps. Open an unapproved app to test interruption, return and restart. Check session history. The native activity is temporary; the Flutter bridge is a later phase.

The service polls usage events approximately every 750 ms, uses elapsed realtime, stops on unapproved app activity, screen off, revoked permission or detected monitoring gap, and stores terminal sessions locally. Detection is best effort: event delivery delays, multi-window, OEM restrictions, force stop, and background execution limitations may make timing imprecise or miss switches. Process death discards the active unverified session; completed records remain. The demo does **not** impose OS-level locks. Strong restriction requires authorized device-owner provisioning and a DPC implementation (Phase 3). Never block emergency access. The special-use foreground-service declaration requires review before Play Store distribution.

## Phase 2: authenticated backend

Prerequisites: JDK 21, Maven 3.9+, Docker Compose, OpenSSL. Start PostgreSQL and supply a random signing secret (never commit it):

```bash
docker compose up -d --wait postgres
export TAXELEA_JWT_SECRET="$(openssl rand -base64 32)"
cd backend
mvn spring-boot:run
```

The server binds to loopback. Use the same secret across restarts to keep valid access tokens. Set a strong independent database password and TLS before deployment. API paths and examples are in [docs/API.md](docs/API.md).

### Integration test gate

```bash
cd backend
mvn test
```

Testcontainers starts PostgreSQL 16 and runs real Flyway migrations, registration, authentication, token rotation, ownership and idempotency checks. Docker must be available; tests are not silently skipped. The tests have been written but **not run** in the creation environment (Maven, Docker, and Android SDK absent).

### Migration safety

V1 is unchanged. V2 creates user accounts and hashed refresh tokens, then copies existing anonymous Phase 1 sessions into `focus_sessions_legacy` and removes them from the active table. This preserves data without assigning an unverified owner. Back up the database before migrating. The legacy table is inaccessible through the REST API; a future explicit, verified import can assign old sessions. A fresh database has an empty legacy table.

### Security model and remaining work

Passwords use Spring Security PBKDF2; access JWTs expire after 15 minutes; 32-byte opaque refresh tokens expire after 30 days and rotate on use. Logout revokes the supplied refresh token only, not already-issued access tokens. Refresh reuse returns 401, but token-family revocation and absolute session lifetime are not implemented. The JWT secret is mandatory. All session reads and writes use the authenticated subject. Clients must retain the same session UUID for retry and never submit an owner ID. Android automatic uploads and secure token storage are not implemented yet. Session durations are client reported, not attested proof of study. Login rate limits, email verification, password recovery, deployment TLS, refresh cleanup, and further security review are required before production exposure. Timezone settings are stored; date-bucket analytics are planned for Phase 5.

See [roadmap](docs/ROADMAP.md) and [device tests](docs/DEVICE_TESTS.md). Existing pinned dependency versions are retained for continuity, not asserted to be current or production-secure.
