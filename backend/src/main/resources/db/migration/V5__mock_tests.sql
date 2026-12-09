CREATE TABLE mock_tests (
 user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 id UUID NOT NULL,
 test_date DATE NOT NULL,
 name VARCHAR(160) NOT NULL CHECK (btrim(name) <> ''),
 preset VARCHAR(10) NOT NULL CHECK (preset IN ('TIER_I','TIER_II','CUSTOM')),
 duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 0 AND 1440),
 source VARCHAR(100) NOT NULL DEFAULT '',
 notes VARCHAR(2000) NOT NULL DEFAULT '',
 PRIMARY KEY(user_id,id)
);
CREATE INDEX mock_tests_date_idx ON mock_tests(user_id,test_date,id);
CREATE TABLE mock_sections (
 user_id UUID NOT NULL,
 mock_id UUID NOT NULL,
 subject VARCHAR(20) NOT NULL CHECK (subject IN ('MATHEMATICS','REASONING','GK_GS','ENGLISH','COMPUTER')),
 questions INTEGER NOT NULL CHECK (questions BETWEEN 1 AND 1000),
 correct INTEGER NOT NULL CHECK(correct BETWEEN 0 AND questions),
 incorrect INTEGER NOT NULL CHECK(incorrect BETWEEN 0 AND questions),
 correct_mark_cents INTEGER NOT NULL CHECK(correct_mark_cents BETWEEN 1 AND 10000),
 wrong_penalty_cents INTEGER NOT NULL CHECK(wrong_penalty_cents BETWEEN 0 AND 10000),
 qualifying BOOLEAN NOT NULL,
 CHECK(correct+incorrect<=questions),
 PRIMARY KEY(user_id,mock_id,subject),
 FOREIGN KEY(user_id,mock_id) REFERENCES mock_tests(user_id,id) ON DELETE CASCADE
);
CREATE TABLE mock_mistakes (
 user_id UUID NOT NULL,
 mock_id UUID NOT NULL,
 id UUID NOT NULL,
 subject VARCHAR(20) NOT NULL CHECK (subject IN ('MATHEMATICS','REASONING','GK_GS','ENGLISH','COMPUTER')),
 topic VARCHAR(120) NOT NULL CHECK(btrim(topic) <> ''),
 reason VARCHAR(30) NOT NULL CHECK(reason IN ('CONCEPT','CALCULATION','TIME_MANAGEMENT','MISREAD','GUESS','OTHER')),
 notes VARCHAR(2000) NOT NULL DEFAULT '',
 reviewed BOOLEAN NOT NULL DEFAULT FALSE,
 PRIMARY KEY(user_id,mock_id,id),
 FOREIGN KEY(user_id,mock_id,subject) REFERENCES mock_sections(user_id,mock_id,subject) ON DELETE CASCADE
);
