CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    display_name VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    timezone VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE refresh_tokens (
    token_hash CHAR(64) PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX refresh_tokens_user_idx ON refresh_tokens(user_id);
-- Phase 1 records have no verified owner. Preserve them outside the authenticated API.
CREATE TABLE focus_sessions_legacy AS TABLE focus_sessions;
DELETE FROM focus_sessions;
ALTER TABLE focus_sessions ADD COLUMN user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE;
ALTER TABLE focus_sessions DROP CONSTRAINT focus_sessions_pkey;
ALTER TABLE focus_sessions ADD PRIMARY KEY (user_id, id);
DROP INDEX focus_sessions_started_idx;
CREATE INDEX focus_sessions_user_started_idx ON focus_sessions(user_id, started_at_ms DESC, id);
