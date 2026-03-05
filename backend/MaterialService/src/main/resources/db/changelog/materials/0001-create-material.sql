--liquibase formatted sql

--changeset Mihail:0101-create-materials
CREATE TABLE materials
(
    id           uuid PRIMARY KEY,
    tutor_id     uuid         NOT NULL,
    title        varchar(512) NOT NULL,
    description  text,
    s3_key       text         NOT NULL,
    content_type varchar(255),
    size_bytes   bigint,
    checksum     varchar(128),
    visibility   varchar(20),
    metadata     jsonb,
    created_at   timestamp,
    updated_at   timestamp,
    deleted      boolean      NOT NULL DEFAULT false,
    deleted_at   timestamp
);

--changeset Mihail:0102-indexes-materials
CREATE INDEX IF NOT EXISTS idx_materials_s3_key ON materials (s3_key);
CREATE INDEX IF NOT EXISTS idx_materials_metadata_gin ON materials USING gin (metadata);

--changeset Mihail:0103-drop-column
alter table materials
    drop column checksum;