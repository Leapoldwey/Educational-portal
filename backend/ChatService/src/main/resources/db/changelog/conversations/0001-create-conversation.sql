--liquibase formatted sql

--changeset Mihail:0101-create-conversation
CREATE TABLE if not exists conversation
(
    id         UUID PRIMARY KEY,
    type       VARCHAR(32)              NOT NULL,
    title      VARCHAR(255),
    metadata   JSONB,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE
);

--changeset Mihail:0102-indexes-for-finding-conversation
CREATE INDEX IF NOT EXISTS ix_conversation_title_trgm ON conversation USING gin (title gin_trgm_ops);
CREATE INDEX IF NOT EXISTS ix_conversation_title_lower ON conversation (lower(title));

--changeset Mihail:0103-add-direct-key-column
ALTER TABLE conversation ADD COLUMN direct_key varchar(100);

--changeset Mihail:0104-add-directkey-unique-index
CREATE UNIQUE INDEX ux_conversation_direct_key_direct
    ON conversation (direct_key)
    WHERE type = 'DIRECT' AND direct_key IS NOT NULL;