CREATE TABLE subjects (
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  id UUID NOT NULL,
  name VARCHAR(100) NOT NULL CHECK (btrim(name) <> ''),
  PRIMARY KEY (user_id,id)
);
CREATE UNIQUE INDEX subjects_name_idx ON subjects(user_id,lower(name));
CREATE TABLE topics (
  user_id UUID NOT NULL,
  subject_id UUID NOT NULL,
  id UUID NOT NULL,
  name VARCHAR(100) NOT NULL CHECK (btrim(name) <> ''),
  PRIMARY KEY(user_id,id),
  UNIQUE(user_id,subject_id,id),
  FOREIGN KEY(user_id,subject_id) REFERENCES subjects(user_id,id) ON DELETE CASCADE
);
CREATE UNIQUE INDEX topics_name_idx ON topics(user_id,subject_id,lower(name));
CREATE TABLE activity_logs (
  user_id UUID NOT NULL,
  id UUID NOT NULL,
  subject_id UUID NOT NULL,
  topic_id UUID,
  activity_date DATE NOT NULL,
  questions_attempted INTEGER NOT NULL CHECK (questions_attempted BETWEEN 0 AND 100000),
  correct_answers INTEGER CHECK (correct_answers BETWEEN 0 AND questions_attempted),
  duration_minutes INTEGER NOT NULL CHECK (duration_minutes BETWEEN 0 AND 1440),
  notes VARCHAR(2000) NOT NULL DEFAULT '',
  CHECK (questions_attempted > 0 OR duration_minutes > 0),
  PRIMARY KEY(user_id,id),
  FOREIGN KEY(user_id,subject_id) REFERENCES subjects(user_id,id) ON DELETE CASCADE,
  FOREIGN KEY(user_id,subject_id,topic_id) REFERENCES topics(user_id,subject_id,id)
);
CREATE INDEX activity_date_idx ON activity_logs(user_id,activity_date,id);
CREATE INDEX activity_subject_date_idx ON activity_logs(user_id,subject_id,activity_date);
CREATE TABLE timetable_slots (
  user_id UUID NOT NULL,
  id UUID NOT NULL,
  subject_id UUID NOT NULL,
  weekday SMALLINT NOT NULL CHECK (weekday BETWEEN 1 AND 7),
  start_time TIME NOT NULL,
  end_time TIME NOT NULL CHECK(end_time > start_time),
  valid_from DATE NOT NULL,
  valid_until DATE CHECK(valid_until >= valid_from),
  target_questions INTEGER NOT NULL CHECK(target_questions BETWEEN 0 AND 100000),
  PRIMARY KEY(user_id,id),
  FOREIGN KEY(user_id,subject_id) REFERENCES subjects(user_id,id) ON DELETE CASCADE
);
CREATE INDEX timetable_user_weekday_idx ON timetable_slots(user_id,weekday,valid_from);
CREATE TABLE timetable_completions (
  user_id UUID NOT NULL,
  slot_id UUID NOT NULL,
  activity_date DATE NOT NULL,
  status VARCHAR(10) NOT NULL CHECK(status IN ('COMPLETED','SKIPPED')),
  PRIMARY KEY(user_id,slot_id,activity_date),
  FOREIGN KEY(user_id,slot_id) REFERENCES timetable_slots(user_id,id) ON DELETE CASCADE
);
CREATE TABLE daily_goals (
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  goal_date DATE NOT NULL,
  target_questions INTEGER NOT NULL CHECK(target_questions BETWEEN 0 AND 100000),
  target_minutes INTEGER NOT NULL CHECK(target_minutes BETWEEN 0 AND 1440),
  PRIMARY KEY(user_id,goal_date)
);
