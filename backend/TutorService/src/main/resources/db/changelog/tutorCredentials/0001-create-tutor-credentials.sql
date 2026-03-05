--liquibase formatted sql

--changeset Mihail:0301-create-tutor-credentials
CREATE TABLE tutor_credentials
(
    id          uuid PRIMARY KEY,
    tutor_id    uuid NOT NULL,
    type        varchar(100),
    file_url    text,
    uploaded_at timestamp,
    verified    boolean NOT NULL DEFAULT false,

    CONSTRAINT fk_tutor_credentials_tutor FOREIGN KEY (tutor_id) REFERENCES tutor_profiles (id) ON DELETE CASCADE
);

--changeset Mihail:0302-indexes-tutor-credentials
CREATE INDEX IF NOT EXISTS idx_tutor_credentials_tutor_id ON tutor_credentials (tutor_id);
CREATE INDEX IF NOT EXISTS idx_tutor_credentials_verified ON tutor_credentials (verified);

