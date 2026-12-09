# Mock test API — v0.6

All endpoints require JWT authentication. All resource IDs are user-scoped; use a client UUID for repeatable PUTs. Dates use the user's configured timezone and cannot be future dates. All mark quantities in the API are hundredths of marks (e.g. 15400 = 154 marks). Accuracy and score percentages are percentages rounded to 2 decimals, null for zero denominator.

Scoring follows the SSC CGL notice dated 21 May 2026, sections 13.8 and 13.9: https://ssc.gov.in/api/attachment/uploads/masterData/NoticeBoards/Notice_of_adv_cgl_2026.pdf (pages 25–26, 29). Tier I: four sections of 25 questions, +2/-0.5. Tier II: Maths 30, Reasoning 30, GK/GS 25, English 45, +3/-1, main maximum 390. Computer 20 questions, +3/-1, qualifying maximum 60, not included in main score. DEST not recorded; no pass/fail claim for ASO–MEA. CUSTOM allows 1–5 distinct named sections, custom hundredth-mark rules, including sectional tests. Official score normalization, rank and percentile are not inferred.

## Endpoints

| Method | Path under /api/v1/mocks | Purpose |
|---|---|---|
| GET | /presets | Exact section configuration |
| PUT | /{id} | Create or replace completed result |
| GET | /{id} | Retrieve result |
| DELETE | /{id} | Delete result and its errors |
| GET | ?from=YYYY-MM-DD&to=YYYY-MM-DD&limit=50&offset=0 | List results |
| GET | /analytics?preset=TIER_I&from=...&to=... | Trend, weighted subject accuracy and main totals |
| PUT | /{mockId}/mistakes/{id} | Create or replace error |
| GET | /{mockId}/mistakes | List error journal |
| DELETE | /{mockId}/mistakes/{id} | Remove error |
| GET | /mistake-summary?from=...&to=... | Topic-level logged and unreviewed error counts |

Example payload for PUT /api/v1/mocks/{client-uuid}:

```json
{
  "name":"Testbook Mock 1",
  "testDate":"2026-12-08",
  "preset":"TIER_I",
  "durationMinutes":60,
  "source":"Testbook",
  "sections":[
    {"subject":"MATHEMATICS","questions":25,"correct":20,"incorrect":3,"correctMarkCents":200,"wrongPenaltyCents":50,"qualifying":false},
    {"subject":"REASONING","questions":25,"correct":20,"incorrect":3,"correctMarkCents":200,"wrongPenaltyCents":50,"qualifying":false},
    {"subject":"GK_GS","questions":25,"correct":20,"incorrect":3,"correctMarkCents":200,"wrongPenaltyCents":50,"qualifying":false},
    {"subject":"ENGLISH","questions":25,"correct":20,"incorrect":3,"correctMarkCents":200,"wrongPenaltyCents":50,"qualifying":false}
  ]
}
```

Server derives score 154/200, 92 attempted, 80 correct, 12 incorrect, 8 unattempted, 86.96% accuracy. It does not trust client scores. Negative totals are allowed. All preset sections are required. Editing a mock preserves mistake rows in retained subjects; deleting a section removes its associated mistake rows. Save is transactional. Same UUID replaces the same result, not a second entry. Distinct UUIDs count separately.

Mistake payload: `{"subject":"MATHEMATICS","topic":"Algebra","reason":"CONCEPT","notes":"Review identities","reviewed":false}`. Reasons: CONCEPT, CALCULATION, TIME_MANAGEMENT, MISREAD, GUESS, OTHER. Topic summary counts journal entries, not actual topic accuracy, because total attempts by topic are not known. Analytics compares a selected preset only; CUSTOM results can have different section composition, so interpret trend cautiously. Same-day order is deterministic by ID, not actual start time.

## Contributions

`GET /api/v1/contributions?metric=MOCKS` counts saved mock results by date. One completed record qualifies even if all questions were unattempted. Combined activity uses max(question, focus, mock level); mock level = min(4, number of mocks). Daily and range output add `mocksCompleted`. Practice-question counts and focus time remain unchanged to avoid duplicate counting. Editing or deletion changes the report immediately on next request. Mock duration does not contribute to measured focus time.
