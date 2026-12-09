# TAXELEA V3 — Inari Edition (source release candidate)

Standalone Android study workspace for SSC CGL ASO–MEA. No Render, Spring Boot server, PostgreSQL, account login, API URL, Docker or laptop runtime is required. Flutter UI, Kotlin focus monitor and notifications, SQLite academic storage. The old Java backend and its deployment files are retained only as optional reference; GitHub's V3 workflow never starts them.


## V3 — Inari Chronicles

V3 adds a five-chapter fictional story, Hikari animated fox companion with five rank auras, 0/500/1000/1500/2000 XP rank thresholds, real-record-derived XP and shrine coins, ten achievements, daily quests and weekly trials, 31 rotating wisdom lines (two attributed anime excerpts and original inspirational lines), shrine-themed light/dark palettes and optional motion. It preserves the complete V2 offline workspace and original logo. See [story design and reward rules](docs/STORY_MODE.md). Rank progress is calculated from academic records; deleting/editing records recalculates XP. The original V2 database is retained; no cloud server or external account.

The V3 workflow publishes a test-signed **prerelease** after successful Flutter analysis, tests and APK compilation. Production/device acceptance and signing continuity remain separate release gates. Export your V2 academic backup before replacing a differently signed install.

## Build using GitHub only (no laptop SDK installation)

1. Extract this ZIP. Open the extracted `taxelea-v3` folder.
2. Upload **its contents** to your GitHub repository root, including hidden `.github/workflows/verify.yml`, `.gitignore`, `mobile/`, `android/`, `focus-core/`, `scripts/`. If replacing V1, replace its `verify.yml` rather than leaving two build workflows. GitHub's web upload may omit hidden directories; check that `verify.yml` is actually present. Commit to `main`.
3. Open repository → Actions → **TAXELEA V3 Inari Edition APK**. Enable workflows if prompted. Use Run workflow on `main` if a push run has not started. No inputs or backend URL.
4. Wait for the actual workflow run to finish. If analysis/tests/build fail, inspect the failed step; no APK is produced on a failed run. On success download artifact **TAXELEA-V3-Inari-APK**, extract its ZIP, then install `app-release.apk` on Android 10+.
5. Grant installation permission only for the app you used to open this APK; disable that permission afterward if desired. Open TAXELEA, allow notifications, install the timetable preset under Schedule, and install standard reminders using the bell icon. In Focus, grant Usage Access and select approved educational apps.

This is source, not a compiled APK. CI uses Flutter's default test signing, NOT a persistent production signing key. Different hosted runners may generate different test signing keys, meaning later APKs may not install over earlier ones. Export academic records before uninstalling; preserve a private signing key for real releases. Do not commit keystores or credentials. Artifact retention is three days, one APK per successful run. GitHub quotas and account limits still apply.

## Features and data

- Single local profile (no online authentication); SQLite stores a versioned workspace JSON document atomically. No network requests from academic screens. Android preferences hold reminders and native focus records; native app usage remains on-device.
- SSC CGL 8 AM preset, Mon–Sat 9h45m / 160 practice questions, Sunday 3h30m, 62h and 960 practice questions per week. Preset is optional; existing conflicts cause transactional rejection. Add sessions, retire effective slots without rewriting history, mark date-wise completion and set daily goals.
- Subject/topic question dump with optional correct counts and manual duration. 365-day heatmap, question/focus/mock/combined streaks with yesterday grace, focus intervals unioned and split at IST midnight. Manual minutes and mock counts are kept separate from measured focus and practice questions.
- Tier I and Tier II mock scores and mistake journal. Computer module excluded from Tier II merit marks. No official rank, percentile or third-party score import. Existing UI supports Tier I/II, not arbitrary custom scoring presets.
- Focus workspace uses Android Usage Access. Unauthorized foreground apps terminate a session when detected; no automatic restart. Managed lock task requires device provisioning; ordinary personal-phone mode is best effort, not an absolute system-wide block. App-wise history is native-only. New local owner ID is separate from previous server accounts; old server records are not automatically migrated.
- Notification builder: title, message, subject label, type, date, IST time (AM/PM), one-time/daily/weekly recurrence, edit, enable/disable, delete, test notification and 52 optional standard reminders (51 weekly blocks + nightly 9:30 PM check-in). Defaults do not track edited timetable automatically; edit them individually. Streak/goal check-ins are scheduled prompts rather than live conditional evaluations.
- Android AlarmManager inexact alarms, reboot/app update/time-change rescheduling, notification permission controls, separate study channel and monochrome shrine status icon. Delivery can be late due to Doze, OEM battery restrictions and permission settings. Force-stop may suppress alarms until reopen; missed one-time reminders are not replayed. Android 13+ permission must be granted.
- Supplied Inari shrine emblem used in header, initialization screen and all five launcher densities; artwork square-padded and resized without redesign.
- Profile icon → Export/Restore backup via Android file picker. Backups are unencrypted JSON academic history, including imported focus intervals. They do not include reminder preferences, native app-wise focus breakdowns, allowlist or managed device settings. Restore replaces local history after confirmation; only restore trusted V2 exports. Export before uninstalling or signing-key changes.

## Change the logo later

Replace `mobile/assets/images/logo.png` (1024px square PNG) and the five density-specific `android/app/src/main/res/mipmap-*/ic_launcher.png` resources. Bootstrap copies the resources to the generated Flutter Android host; no icon-generation plugin required. Notification status icon is separate: `android/app/src/main/res/drawable/ic_study_notification.xml`.

## Optional local development

Flutter 3.38.5, Android SDK API 35/36, JDK 17 and Python 3. From root: `bash scripts/bootstrap-mobile.sh`, then `cd mobile; flutter analyze; flutter test; flutter run`. No API_BASE. Bootstrap generates `mobile/android` (ignored by git) and copies Kotlin resources. Java 21 and Kotlin compiler are needed only for optional legacy domain regression scripts.

## Verification

See `docs/V2_TEST_REPORT.txt` and `docs/V2_DEVICE_CHECKLIST.md`. 246 previous Kotlin/Java domain checks and 9 new pure Kotlin timing checks passed; synthetic Android host and static configuration checks passed. These are not a compiled Flutter app or on-device notification validation. 14 Flutter tests (6 previous, 8 new) authored, not executed here because Flutter/Android SDK are unavailable. GitHub Actions must compile/test before APK installation. No promise of 100% production readiness.

## Credits

- Official TAXELEA Inari Shrine emblem: created by Taxelea, the project owner.
- Application source code and original fictional story: generated by ChatGPT (OpenAI) for the project owner.
- Hikari animated companion artwork: generated by OpenAI; rank aura variants composed for TAXELEA.
