# TAXELEA 1.0.0-rc.1 — Android StudyOS

Cumulative source from phases 1–8. SSC CGL / ASO–MEA study workspace: approved-app focus timer, 8:00 AM embedded timetable (12-hour AM/PM), question dump, contribution streaks, Tier I/II mock analytics, and Spring Boot/PostgreSQL persistence. This is a **source release candidate**, not a verified APK.

## Phase 8 additions
- Automated GitHub Actions build/test workflow for backend and Android, with test report/JAR/APK artifacts on successful builds.
- Backend Dockerfile and HTTPS deployment configuration (Caddy + PostgreSQL).
- Release endpoint validation, local verification script, release gate and device acceptance checklist.
- Flutter creation of recurring study sessions and editing of daily targets.

## Local verification
Java 21, Kotlin compiler and Python 3:
```sh
bash scripts/verify-local.sh
```
246 domain checks and 9 release URL checks passed; synthetic Android host and XML/shell checks passed. See `docs/RC_LOCAL_TESTS.txt`. Maven, Docker, Flutter and Android SDK are unavailable in the authoring environment and network dependency downloads are blocked. No APK, full build or deployment has been performed.

## Start local backend
Java 21, Maven 3.9+, Docker:
```sh
docker compose up -d
export TAXELEA_JWT_SECRET=$(openssl rand -base64 32)
cd backend
mvn verify
mvn spring-boot:run
```
Keep the secret stable across restarts. Back up existing databases before migration. Flyway migrations V1–V5.

## Build mobile
From the repository root, install Flutter (CI targets 3.38.5), Android SDK, JDK 17, Python 3; accept Android SDK licenses. The generated host is not committed; bootstrap once.
```sh
bash scripts/bootstrap-mobile.sh
cd mobile
flutter analyze --no-fatal-infos
flutter test
flutter build apk --debug --dart-define=API_BASE=http://10.0.2.2:8080/api/v1
```
Debug APK expected at `mobile/build/app/outputs/flutter-apk/app-debug.apk` after successful build. Emulator uses 10.0.2.2. On a USB-connected physical device, `adb reverse tcp:8080 tcp:8080` and rebuild debug with `API_BASE=http://127.0.0.1:8080/api/v1`. Do not use real credentials over unencrypted debug HTTP.

## Automated builds
Copy the entire project directory (including `.github/`) into a GitHub repository root, push, then open Actions → TAXELEA verification and Android build. The workflow is provided but has not run. Backend runs Testcontainers; Android bootstraps Flutter host, analyzes, tests and builds a debug APK. If successful, the artifacts are downloadable from the run. Optional workflow dispatch with an HTTPS API URL builds a test-signed release candidate; a production release needs the owner's own signing key and full device validation. See `docs/RELEASE_GATE.md`.

## Deploy and sign
See `deploy/README.md` for the optional HTTPS deployment configuration. Build a release only after deploying a reachable backend. Flutter's generated template may use a debug signing key for its release build: replace that signing configuration with a private owner-controlled release key before distributing the app. No credentials, domain, cloud resources or signing keys have been created here.

## Documentation
- `docs/RELEASE_GATE.md` — exact open gates and device checklist
- `docs/RC_LOCAL_TESTS.txt` — executed tests
- `mobile/README.md` — mobile workflow and limitations
- `docs/API.md` — authentication and focus
- `docs/ACADEMIC_API.md` — academic data
- `docs/SSC_CGL_PRESET.md` — embedded schedule
- `docs/CONTRIBUTION_API.md` — streaks and heatmap
- `docs/MOCK_API.md` — mock scores and mistakes
- `docs/MANAGED_DEVICE.md` — optional managed device configuration

## Important limitations
Personal phone restrictions are best effort; true lockdown needs a provisioned managed device and a tested recovery path. A blocked launch may not generate a foreground event. The system cannot guarantee an allowed app is used for studying. Focus time is tracked locally and uploaded on return to the authenticated app; academic edits require connectivity. Automatic third-party score imports are not available. This release candidate is not yet production-ready.
