# Phase 2 REST API

Base: `http://127.0.0.1:8080/api/v1`. JSON requests use `Content-Type: application/json`. Only the four authentication POST endpoints are public. All other endpoints require `Authorization: Bearer <accessToken>`.

| Method | Path | Purpose |
|---|---|---|
| POST | /auth/register | Create account and issue tokens (201) |
| POST | /auth/login | Issue tokens (200) |
| POST | /auth/refresh | Rotate refresh token (200) |
| POST | /auth/logout | Revoke supplied refresh token (204) |
| GET | /users/me | Get own profile |
| PATCH | /users/me | Update display name and timezone |
| POST | /focus/sessions | Upload finalized session (201 or 200 on identical retry) |
| GET | /focus/sessions?limit=100&offset=0 | Paginated own session history |
| GET | /focus/statistics | Own aggregate focus statistics |

Registration payload:

```json
{"email":"student@example.com","displayName":"Student","password":"replace-with-strong-password","timezone":"Asia/Kolkata"}
```

Login uses `email`, `password`; refresh and logout use `refreshToken`. Token responses contain `accessToken`, `refreshToken`, `expiresIn` (900 seconds), `tokenType` (Bearer). Save new refresh tokens atomically; concurrent refresh should be serialized on the client. A lost refresh response may require login. Profile update uses `displayName`, `timezone`. No password hashes are returned.

Session example (fixed historical timestamp):

```json
{"id":"aa61e3bd-3909-4b98-b025-669ca1723fd7","startedAtMs":1760000000000,"endedAtMs":1760000060000,"durationMs":60000,"status":"COMPLETED","reason":"MANUAL_STOP"}
```

Only terminal states are accepted; `COMPLETED` requires `MANUAL_STOP`, `INTERRUPTED` requires an interruption reason. Duration must equal end minus start, max seven days. End may not be more than five minutes in the future. Duplicate IDs are scoped to user: identical payload 200; differing payload 409. Unknown JSON fields including userId are rejected. Upload is retry-safe, not a complete mobile offline queue.

Local test (requires curl and jq):

```bash
BASE=http://127.0.0.1:8080/api/v1
TOKENS=$(curl --fail-with-body -s "$BASE/auth/register" -H 'Content-Type: application/json' -d '{"email":"student@example.com","displayName":"Student","password":"local-test-password-123","timezone":"Asia/Kolkata"}')
ACCESS=$(printf '%s' "$TOKENS" | jq -er .accessToken)
curl -i "$BASE/users/me" -H "Authorization: Bearer $ACCESS"
curl -i "$BASE/focus/sessions" -H "Authorization: Bearer $ACCESS" -H 'Content-Type: application/json' -d '{"id":"aa61e3bd-3909-4b98-b025-669ca1723fd7","startedAtMs":1760000000000,"endedAtMs":1760000060000,"durationMs":60000,"status":"COMPLETED","reason":"MANUAL_STOP"}'
curl -i "$BASE/focus/statistics" -H "Authorization: Bearer $ACCESS"
```

Registration conflict: use login if account already exists. Never log tokens in production. Use a TLS endpoint outside local development.
