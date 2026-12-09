# Phase 4 academic API
All routes are authenticated with `Authorization: Bearer <accessToken>` and use `/api/v1`. All dates are ISO local calendar dates (YYYY-MM-DD); the user's configured timezone defines today. All IDs are UUIDs.

| Method | Route | Body/parameters |
|---|---|---|
| GET | /subjects | list |
| POST | /subjects | `{ "name": "Quantitative Aptitude" }` |
| PUT | /subjects/{id} | same body, rename |
| GET | /subjects/{id}/topics | list |
| POST | /subjects/{id}/topics | `{ "name": "Algebra" }` |
| PUT | /subjects/{id}/topics/{topicId} | rename |
| PUT | /activities/{id} | activity body below; create or replace |
| GET | /activities/{id} | one record |
| DELETE | /activities/{id} | delete |
| GET | /activities | `from`, `to`, optional `subjectId`, `limit` (1–500), `offset` |
| POST | /timetable | recurring slot body below |
| GET | /timetable | `from`, `to` (1–31 days inclusive); expanded occurrences |
| PUT | /timetable/{id}/retire | `{ "validUntil": "YYYY-MM-DD" }` |
| DELETE | /timetable/{id} | cancel a slot that has not become effective |
| PUT | /timetable/{id}/completions/{date} | `{ "status": "COMPLETED" }` (or SKIPPED/PENDING) |
| PUT | /goals/{date} | `{ "targetQuestions": 100, "targetMinutes": 300 }` |
| GET | /academic/daily/{date} | daily totals, planned minutes, completion, goal |

## Activity body
```json
{"subjectId":"00000000-0000-4000-8000-000000000001","topicId":null,"activityDate":"2026-12-08","questionsAttempted":50,"correctAnswers":42,"durationMinutes":90,"notes":"Algebra practice"}
```
Use a real subject ID returned by POST. Generate one UUID per new activity on the mobile client and use the same ID for retries. PUT is full replacement, last-write-wins; it is not an immutable upload. `correctAnswers:null` means accuracy not recorded, not zero correct. A time-only entry with zero questions is permitted. Future entries are rejected. History list ranges are limited to 366 days per request. Correct and scoredAttempts are aggregated separately to avoid treating unscored entries as wrong answers. "Questions attempted" is the logged practice count, not necessarily correct answers.

## Recurring slot body
```json
{"subjectId":"00000000-0000-4000-8000-000000000001","weekday":2,"startTime":"07:00","endTime":"09:00","validFrom":"2026-12-08","validUntil":null,"targetQuestions":50}
```
Use today's or a future validFrom date. Weekday is ISO Monday=1, Sunday=7. Time is minute precision in local time; overnight slots are not supported. Overlaps on actual shared recurrence dates are rejected with 409. Slot definitions cannot be edited in place; retire an effective slot and create a replacement beginning the next eligible date. Retire is inclusive; it cannot change previous dates. Future definitions can be deleted. Completion is separate per date, and PENDING removes a prior completion. Marking a slot complete never creates a question log automatically. Future completions are rejected. Subjects/topics can be renamed but deletion is intentionally absent to preserve records. Duplicate names within their scope are rejected (case-insensitive).

## Daily summary
`questionsAttempted`, `correctAnswers`, `scoredAttempts`, `accuracy` (percent or null), `loggedMinutes`, `plannedMinutes`, `plannedQuestions`, `plannedSlots`, `completedSlots`, `goal` (object or null). Manual logged minutes and device-measured focus hours are separate; do not add them together. The daily summary does not yet include device-measured time or mock results. Phase 5 will implement streaks and timezone-aware focus aggregation. Date range endpoints use inclusive bounds.

## Errors
400 invalid input, 401 unauthenticated, 404 unknown or other-user resource, 409 duplicate names or overlapping schedule. Subject/topic foreign keys include the authenticated owner. A user row lock serializes timetable creation/retirement/completion. All requests derive ownership from JWT subject, not request bodies.

## SSC CGL preset (v0.4.1)
See [preset API](SSC_CGL_PRESET.md). Timetable create optionally accepts `title` and `activityType` (`GENERAL`, `LECTURE`, `PRACTICE`, `REVISION`, `MOCK`, `ANALYSIS`). Both fields are returned with slots; omission preserves the original API behavior.
