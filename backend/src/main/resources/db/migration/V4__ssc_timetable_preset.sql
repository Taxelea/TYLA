ALTER TABLE timetable_slots ADD COLUMN title VARCHAR(100) NOT NULL DEFAULT '';
ALTER TABLE timetable_slots ADD COLUMN activity_type VARCHAR(12) NOT NULL DEFAULT 'GENERAL'
    CHECK (activity_type IN ('GENERAL','LECTURE','PRACTICE','REVISION','MOCK','ANALYSIS'));
CREATE TABLE timetable_preset_installs (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    preset_id VARCHAR(100) NOT NULL,
    valid_from DATE NOT NULL,
    installed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY(user_id,preset_id,valid_from)
);
