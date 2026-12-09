# Contribution API (v0.5)

Authenticated `GET /api/v1/contributions?metric=COMBINED&from=2026-12-01&to=2026-12-08`.
Dates are ISO local dates; defaults are a 365-day window through today in the user's stored timezone. Inclusive ranges of 1–366 days are supported. Week/month/year views use the same endpoint (client supplies the dates). `metric`: `QUESTIONS`, `FOCUS`, or `COMBINED` (default).

```json
{
  "from": "2026-12-08",
  "to": "2026-12-08",
  "timezone": "Asia/Kolkata",
  "metric": "COMBINED",
  "streak": {"current": 1, "longest": 1, "lastActiveDate": "2026-12-08"},
  "activeDays": 1,
  "questionsAttempted": 160,
  "manualMinutes": 255,
  "focusMillis": 35100000,
  "days": [{"date":"2026-12-08","questionsAttempted":160,"manualMinutes":255,"focusMillis":35100000,"active":true,"level":4}]
}
```
Illustrative response assumes a full day already recorded. All dates included, including zero-activity days. Range totals and `activeDays` use the selected window; streaks use all history through `to`, even outside that window. If today has no activity, yesterday's current streak is retained until today ends. Historical `to` dates are closed: they must be active for a nonzero current streak. `lastActiveDate` is null for no qualifying history.

| Level | Questions | Focus time |
|---|---|---|
| 0 | 0 | less than 1 min |
| 1 | 1–24 | 1 min to under 1 h |
| 2 | 25–49 | 1 h to under 3 h |
| 3 | 50–99 | 3 h to under 6 h |
| 4 | 100+ | 6 h or more |

Combined uses the maximum level of both metrics, not their sum. Counts are **attempted** questions, not necessarily correctly solved questions. Manual logged time is exposed separately and does not qualify for focus streaks. Timetable checkmarks are not contributions. Mock contributions are deferred to Phase 6. Finalized completed and interrupted focus sessions are both counted; the stored duration before interruption is preserved. Overlapping intervals from different devices are unioned before allocation, and intervals are clipped at the report cutoff. Split at local midnight, accounting for DST. Changing timezone rebuckets recorded focus intervals; manually entered activity dates remain unchanged. Only authenticated owner's records are selected. No migration or scheduled job required; source records are re-read under a repeatable-read transaction, so edits/deletions are reflected on the next request. Lifetime aggregation reads historical records; benchmark and add incremental rollups if it becomes expensive. Device-reported sessions are not proof of genuine study. Live sessions only appear after successful finalization and sync; mobile upload remains pending.

Run `./scripts/test-contributions.sh` for standalone Java checks. Database-backed integration test requires Maven and Docker/Testcontainers.

## v0.6 extension

New `MOCKS` metric and `mocksCompleted` fields on day and report records. Combined mode also counts saved mock results. Practice questions and measured focus time do not include mock counts or durations. See [Mock API](MOCK_API.md).
