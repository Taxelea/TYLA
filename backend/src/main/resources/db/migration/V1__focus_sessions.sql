CREATE TABLE focus_sessions (
    id UUID PRIMARY KEY,
    started_at_ms BIGINT NOT NULL CHECK (started_at_ms >= 0),
    ended_at_ms BIGINT NOT NULL,
    duration_ms BIGINT NOT NULL CHECK (duration_ms BETWEEN 0 AND 604800000),
    status VARCHAR(16) NOT NULL CHECK (status IN ('COMPLETED','INTERRUPTED')),
    reason VARCHAR(40) NOT NULL,
    CHECK (ended_at_ms >= started_at_ms AND ended_at_ms - started_at_ms = duration_ms),
    CHECK ((status='COMPLETED') = (reason='MANUAL_STOP'))
);
CREATE INDEX focus_sessions_started_idx ON focus_sessions(started_at_ms DESC);
