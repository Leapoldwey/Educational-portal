--liquibase formatted sql

--changeset Mihail:0201-create-conversation-participant
CREATE TABLE if not exists conversation_participant
(
    id                   UUID PRIMARY KEY,
    conversation_id      UUID                     NOT NULL,
    user_id              UUID                     NOT NULL,
    role                 VARCHAR(32),
    display_name         VARCHAR(255),
    avatar_url           VARCHAR(512),
    last_read_message_id UUID,
    deleted_for_user     BOOLEAN                  NOT NULL DEFAULT FALSE,
    joined_at            TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_cp_conversation
        FOREIGN KEY (conversation_id)
            REFERENCES conversation (id)
            ON DELETE CASCADE
);

--changeset Mihail:0202-indexes-conversation
CREATE UNIQUE INDEX IF NOT EXISTS ux_cp_conversation_user ON conversation_participant (conversation_id, user_id);
CREATE INDEX IF NOT EXISTS ix_cp_user_not_deleted ON conversation_participant (user_id) WHERE deleted_for_user = FALSE;