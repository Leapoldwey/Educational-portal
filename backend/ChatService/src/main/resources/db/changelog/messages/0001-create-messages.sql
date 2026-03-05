--liquibase formatted sql

--changeset Mihail:0301-create-message
CREATE TABLE IF NOT EXISTS message
(
    id              UUID PRIMARY KEY,
    conversation_id UUID                     NOT NULL,
    from_user_id    UUID                     NOT NULL,
    content         TEXT,
    attachments     JSONB,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    edited_at       TIMESTAMP WITH TIME ZONE,
    deleted         BOOLEAN                  NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_message_conversation
        FOREIGN KEY (conversation_id)
            REFERENCES conversation (id)
            ON DELETE CASCADE
);

--changeset Mihail:0302-index-message-conversation-created
CREATE INDEX IF NOT EXISTS ix_message_conversation_created ON message (conversation_id, created_at DESC);
CREATE INDEX IF NOT EXISTS ix_message_content_trgm ON message USING gin (content gin_trgm_ops);

--changeset Mihail:0303-change-attachments-type
ALTER TABLE message DROP COLUMN attachments;

ALTER TABLE message ADD COLUMN attachments JSONB;
