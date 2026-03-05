--liquibase formatted sql

--changeset Mihail:0701-create-attachments
CREATE TABLE attachments
(
    id               uuid primary key,
    conversation_id  uuid,
    uploader_id      uuid                    not null,
    storage_key      varchar(1024)           not null,
    filename         text                    not null,
    content_type     varchar(100)            not null,
    size             bigint,
    status           varchar(50),
    created_at       TIMESTAMPTZ not null,
    verified_at      TIMESTAMPTZ,
    rejection_reason varchar(1000)
);

--changeset Mihail:0701-indexes-outbox-event
CREATE INDEX ix_attachments_conversation ON attachments (conversation_id);
CREATE INDEX ix_attachments_uploader ON attachments (uploader_id);