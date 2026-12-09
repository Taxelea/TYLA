# Release gate — TAXELEA 1.0.0-rc.1

This is a **source release candidate**, not a compiled, signed, deployed, or production-verified release. Do not call the project 100% complete until all required gates pass. A personal phone provides best-effort usage monitoring, not a system-wide lock. Managed-device lockdown is opt-in and requires provisioning, explicit consent and a tested recovery path.

## Verification status

| Gate | Status | Evidence / action |
|---|---|---|
| Pure Kotlin and Java domain checks | PASS | 246 checks executed, `RC_LOCAL_TESTS.txt` |
| HTTPS release URL validation | PASS | 9 checks executed |
| Synthetic mobile host overlay | PASS | XML/source layout checks; not Gradle compilation |
| Shell syntax and XML parsing | PASS | Local verification script |
| Spring Boot compile and PostgreSQL integration tests | NOT RUN | GitHub Actions backend job / `mvn verify` |
| Flutter static analysis and six unit tests | NOT RUN | GitHub Actions Android job |
| Android debug APK | NOT BUILT | GitHub Actions Android job |
| Backend deployment and HTTPS | NOT DEPLOYED | User-owned host/domain required |
| End-to-end tests on Android emulator | NOT RUN | Test checklist below |
| Physical phone timer and lock restrictions | NOT RUN | Test checklist below |
| Release signing and install/upgrade | NOT RUN | Private signing credentials required |

## Device acceptance checklist (record OS version, model, elapsed values, result)

1. Install debug APK on a test emulator. Connect local backend. Register and log in; verify sign-out, restart, token rotation and account isolation.
2. Install the ASO–MEA preset from today. Verify first lecture starts at 8:00 AM, 2+2+1 hours of lectures, 160 practice questions, 9h45m planned on Mon–Sat, Sunday 3h30m. Repeat install; no duplicate slots. Create a non-conflicting recurring slot; reject overlap. Edit today's goals. Verify AM/PM display.
3. Grant Usage Access; approve Discord and installed educational apps. Start focus. Switch between approved apps and return. Time continues. Testbook/teacher apps require separate installations/accounts. Confirm local per-app totals.
4. Open an unapproved app. In personal-phone mode, session must end (subject to device event latency); it does not guarantee blocking launch. Confirm earned time before the violation, no automatic resume, manual restart and no unapproved time in ledger. Test rapid switching; record any missed events as defects.
5. Screen off, permission revocation, process kill, clock change, device sleep, battery saver, long session, reboot and notification stop. Verify fail-safe behavior and no unverified time. If monitoring dies, confirm lost-session recovery.
6. On a separately provisioned, authorized managed test device only: verify emergency access, allowed launches, blocked non-allowlisted tasks, manual exit, original policy restoration, failed start and reboot recovery. Blocked attempts may never produce foreground events, so a rejected launch alone may not interrupt the timer. Do not enable on primary phone before recovery has been verified.
7. Record focus while offline after authentication. Reconnect and return to Flutter; verify one upload per ID, even after retries and process restart. Verify no cross-account upload; anonymous legacy sessions remain local. Academic records still require network.
8. Add, edit and delete daily question logs. Check accuracy, date boundaries, streaks, heatmap and missing-day behavior. Verify overlap deduplication for contribution hours.
9. Add Tier I and Tier II mocks; confirm negative marking, separate computer scores, mock count, mistake review and contribution recalculation. Third-party results are manually entered.
10. Check small-screen rendering, orientation, large fonts, permission denials, slow or unreachable backend, battery consumption over a representative session and app background/foreground transitions. Record defects rather than marking these cases passed.
11. Deploy backend to HTTPS on a user-owned host. Check TLS, firewall, authentication, backup and restore. Do not expose PostgreSQL publicly. Configure edge rate limiting, monitoring, and privacy/retention controls before a public launch.
12. Sign with an owner-controlled release keystore; install and test upgrade from the previous compatible signed build. Never share or commit the keystore/password. Release certificate must remain stable for updates.

## Known outstanding feature scope

True lockdown on ordinary unmanaged phones is not guaranteed. Public release must validate foreground service permissions and distribution policies. App usage is a proxy for study, not evidence of learning. Automatic Testbook/teacher-app result imports need official APIs/permission. Offline academic mutations, server-side per-app durations, topic/profile editors, timetable retirement/edit UI, DEST tracking and fully Flutter-native focus screen are not delivered in this candidate. These are separate from the release gates above. No iOS strict focus implementation.
