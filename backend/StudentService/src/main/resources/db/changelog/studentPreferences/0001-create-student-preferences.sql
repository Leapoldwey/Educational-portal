--liquibase formatted sql

--changeset Mihail:0202-create-student-preferences
CREATE TABLE IF NOT EXISTS student_preferences
(
    id                  uuid PRIMARY KEY,
    student_id          uuid    NOT NULL UNIQUE,
    notification_email  boolean NOT NULL DEFAULT true,
    notification_push   boolean NOT NULL DEFAULT true,
    preferred_languages jsonb,
    min_price           numeric(10, 2),
    max_price           numeric(10, 2),
    created_at          timestamp,
    updated_at          timestamp,
    CONSTRAINT fk_student_preferences_student FOREIGN KEY (student_id) REFERENCES student_profiles (id) ON DELETE CASCADE
);

--changeset Mihail:0202-indexes-tutor-experiences
CREATE INDEX IF NOT EXISTS idx_student_preferences_min_price ON student_preferences (min_price);
CREATE INDEX IF NOT EXISTS idx_student_preferences_max_price ON student_preferences (max_price);

--changeset Mihail:0203-delete-columns
alter table student_preferences
    drop column notification_email;
alter table student_preferences
    drop column notification_push;