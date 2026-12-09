# TAXELEA v0.5 — Streak & Contribution Engine

Cumulative source, Phases 1–4. Adds authenticated subject/topic management, question/activity records, weekly recurring timetable, date-specific completion and daily targets to the existing Spring Boot/PostgreSQL backend.

## Run

1. Install Java 21, Maven 3.9+, Docker and Android Studio (for the existing native focus workspace).
2. Start PostgreSQL: `docker compose up -d`.
3. Generate a random signing secret: `export TAXELEA_JWT_SECRET=$(openssl rand -base64 32)`.
4. Start the backend: `cd backend && mvn spring-boot:run` (default localhost:8080).
5. Flyway applies V1–V4 automatically; back up existing data before migrating.
6. Register an account via `/api/v1/auth/register`, then send the access token as Bearer authorization. See [authentication API](docs/API.md) and [academic API](docs/ACADEMIC_API.md).

## Verification

From the root:

```bash
./scripts/test-academic.sh
./scripts/test-core.sh
cd backend && mvn test
```

The first two commands ran successfully here: 26 Java academic rule checks and 20 Kotlin focus checks. Seven Spring Boot/Testcontainers integration test methods are present (four inherited, three new), not executed. Maven, PostgreSQL/Docker and Android SDK are unavailable here. No build/APK is claimed. The new academic functionality is API-only; it is not yet wired to Android or Flutter screens. Focus device tests, app-wise server upload and automatic synchronization remain pending. Logged manual duration and device focus time remain separate. Timetable edits use retirement/replacement instead of in-place mutation. No overnight slots or subject/topic deletions. See [Phase 3 setup and limitations](docs/PHASE3_README.md), [roadmap](docs/ROADMAP.md), [academic checks](docs/ACADEMIC_TEST_RESULTS.txt) and [core checks](docs/CORE_TEST_RESULTS.txt).

## v0.4.1 — SSC CGL / ASO MEA timetable
Built-in optional recurring preset, with lecture/practice categories and 51 weekly slots. See [SSC CGL preset documentation](docs/SSC_CGL_PRESET.md). Apply via authenticated timetable preset endpoint. No existing schedules are overwritten. Native/Flutter UI wiring and full backend build remain pending.

## v0.4.2 — 8 AM timetable
Revised SSC CGL preset starts at 8:00 AM every day; Monday–Saturday ends at 9:00 PM. Display strings use 12-hour AM/PM while API inputs remain ISO LocalTime. Existing v1 schedules remain unchanged until retired/replaced. See [preset documentation](docs/SSC_CGL_PRESET.md).

## v0.5 — Contribution engine

Adds an authenticated 365-day heatmap, question/focus/combined streaks, longest streak and range statistics. Focus time is deduplicated and split at local midnight. No database migration required. See [Contribution API](docs/CONTRIBUTION_API.md). The 8 AM SSC CGL preset is unchanged.

Run `./scripts/test-contributions.sh` (36 standalone Java checks passed). New integration test is authored but not executed here. Maven, Docker, PostgreSQL and Android SDK remain unavailable. No APK or working mobile integration is claimed.
