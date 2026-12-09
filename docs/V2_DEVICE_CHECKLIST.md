# V2 release gates (pending real Android)

- CI: resolve Flutter dependencies, analyze, execute all tests, compile test-signed APK.
- Fresh install offline/airplane mode: open local profile, install preset, add subject/topic activity, edit/delete, restart process, verify persistent history and analytics.
- Tier I/II: save test, check exact marks/qualifying computer, edit and delete mistake records.
- Focus: grant usage access, start session, switch between approved apps, attempt restricted app, confirm preserved duration and fresh restart; check screen-off, revoked permission and background/service loss. Verify native session import is idempotent. For managed lock, separately provision and test safe exits.
- Reminders: enable notifications, test instant alert; create a future one-time reminder, daily/weekly reminders, edit, disable, delete. Check notification click opens TAXELEA. Check after device reboot, package upgrade and time change. Test in Doze and battery restriction scenarios; expect possible delay. Check denial of notification permission and recovery. Standard set has 52 reminders. Confirm check-ins are not conditional.
- Backup: create trusted JSON export, edit a record, restore after confirmation, verify restored academic data and unchanged profile identity. Verify invalid JSON rejection; no native preferences in backup. Keep backup before uninstalling.
- App icon: inspect Android launcher and header at small sizes. Check release signing continuity before distributing updates.
