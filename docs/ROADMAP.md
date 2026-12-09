# Roadmap and acceptance gates

| Phase | Deliverables | Gate | Status |
|---|---|---|---|
| 1 Foundation/focus | domain engine, Android monitoring POC, local session history, API scaffold | unit tests + Android device tests | domain passed; device pending |
| 2 Backend | accounts, JWT, Flyway migrations, ownership, offline sync, idempotency | integration tests, unauthorized access denied | source + tests written; execution and mobile sync pending |
| 3 Workspace/lock | installed apps, allowlist, launch, DPC managed-device lock, emergency exit | real-device restrictions validated | workspace, local attribution and opt-in DPC source written; domain tests passed; device gate pending |
| 4 Dump/timetable | date/topic question logs, recurring schedule, completion, goals | CRUD and per-day data consistency | API and migration written; 26 domain checks passed; integration and mobile UI pending |
| 5 Streaks | calendar and study-hours metrics, timezone boundaries, edits | tests across gaps, midnight, DST | API source; 44 domain checks passed; integration pending |
| 6 Mock analytics | score and section records, normalized graphs, manual imports | verified calculations | source + migration; 34 standalone checks passed; integration pending |
| 7 Flutter | integrated mobile screens, native channels, offline queue | end-to-end app workflows | planned |
| 8 Release | security, permissions, backup, APK, distribution | acceptance suite passes | planned |

Design choices: earned time before violation retained; restart creates a new session; screen off interrupts; configuration immutable during session; TAXELEA always allowed. Third-party score synchronization requires authorized provider APIs or manual imports. No scraping credentials or reading app contents. Device-level restrictions must be user-consented, reversible and safe.

Phase 4: manual logged minutes are separate from measured focus time; unknown accuracy is nullable; effective-dated weekly schedules preserve past completions.
