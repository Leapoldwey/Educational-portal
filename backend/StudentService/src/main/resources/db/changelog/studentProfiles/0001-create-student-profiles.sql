--liquibase formatted sql

--changeset Mihail:0101-create-student-profiles
CREATE TABLE IF NOT EXISTS student_profiles
(
    id             uuid PRIMARY KEY,
    user_id        uuid        NOT NULL UNIQUE,
    display_name   varchar(255),
    avatar_url     text,
    phone          varchar(32),
    timezone       varchar(64),
    bio            text,
    learning_goals jsonb,
    status         varchar(50) NOT NULL,
    created_at     timestamp,
    updated_at     timestamp
);

--changeset Mihail:0102-indexes-student-profiles
CREATE INDEX IF NOT EXISTS idx_student_profiles_user_id ON student_profiles (user_id);
CREATE INDEX IF NOT EXISTS idx_student_profiles_status ON student_profiles (status);

--changeset Mihail:0103-indexes-for-searching-students
CREATE INDEX IF NOT EXISTS ix_student_name_trgm ON student_profiles USING gin (display_name gin_trgm_ops);
CREATE INDEX IF NOT EXISTS ix_student_name_lower ON student_profiles (lower(display_name));