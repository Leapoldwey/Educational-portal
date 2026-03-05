--liquibase formatted sql

--changeset Mihail:0901-create-tutor-processed-event
CREATE TABLE attachments
(
    id           uuid PRIMARY KEY,
    uploader_id  uuid        NOT NULL,
    storage_key  text        NOT NULL UNIQUE,
    filename     text        NOT NULL,
    content_type varchar(100) not null,
    size   bigint,
    status       varchar(50),
    material_id  uuid,
    created_at   timestamptz   NOT NULL,
    verified_at  timestamptz,
    deleted      boolean     NOT NULL DEFAULT false,
    deleted_at   timestamptz
);

--changeset Mihail:0902-indexes-outbox-event
CREATE INDEX IF NOT EXISTS idx_attachments_uploader ON attachments (uploader_id);
CREATE INDEX IF NOT EXISTS idx_attachments_status ON attachments (status);
CREATE INDEX IF NOT EXISTS idx_attachments_material ON attachments (material_id);

--changeset Mihail:0903-rename-column
ALTER TABLE attachments
    RENAME COLUMN material_id to credential_id;