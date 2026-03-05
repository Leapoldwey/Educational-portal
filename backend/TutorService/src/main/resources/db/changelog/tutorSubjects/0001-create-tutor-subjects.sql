--liquibase formatted sql

--changeset Mihail:0601-create-tutor-subjects
CREATE TABLE tutor_subjects
(
    id           uuid PRIMARY KEY,
    tutor_id     uuid NOT NULL,
    subject_id   uuid NOT NULL,
    level        varchar(100),
    hourly_rate  numeric(8,2),
    note         text,
    is_active    boolean NOT NULL DEFAULT true,
    created_at   timestamp,
    updated_at   timestamp,

    CONSTRAINT fk_tutor_subjects_tutor FOREIGN KEY (tutor_id) REFERENCES tutor_profiles (id) ON DELETE CASCADE,

    CONSTRAINT fk_tutor_subjects_subject FOREIGN KEY (subject_id) REFERENCES subjects (id) ON DELETE RESTRICT,

    CONSTRAINT uq_tutor_subject UNIQUE (tutor_id, subject_id)
);

--changeset Mihail:0602-indexes-tutor-subjects
CREATE INDEX IF NOT EXISTS idx_tutor_subjects_tutor_id ON tutor_subjects (tutor_id);
CREATE INDEX IF NOT EXISTS idx_tutor_subjects_subject_id ON tutor_subjects (subject_id);
CREATE INDEX IF NOT EXISTS idx_tutor_subjects_is_active ON tutor_subjects (is_active);

