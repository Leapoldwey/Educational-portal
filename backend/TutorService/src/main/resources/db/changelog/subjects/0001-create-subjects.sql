--liquibase formatted sql

--changeset Mihail:0201-create-subjects
CREATE TABLE subjects
(
    id          uuid PRIMARY KEY,
    code        varchar(100) NOT NULL UNIQUE,
    name        varchar(100) NOT NULL,
    category    varchar(100),
    description text,
    created_at  timestamp,
    updated_at  timestamp
);

--changeset Mihail:0202-indexes-subjects
CREATE INDEX IF NOT EXISTS idx_subjects_name ON subjects (name);
CREATE INDEX IF NOT EXISTS idx_subjects_category ON subjects (category);
CREATE INDEX IF NOT EXISTS idx_subjects_code_lower ON subjects (lower(code));

--changeset Mihail:0203-indexes-for-finding-subject
CREATE INDEX IF NOT EXISTS ix_subject_name_trgm ON subjects USING gin (name gin_trgm_ops);
CREATE INDEX IF NOT EXISTS ix_subject_name_lower ON subjects (lower(name));