--liquibase formatted sql

--changeset Mihail:0401-create-message-status
CREATE TABLE IF NOT EXISTS message_status
(
    id         UUID PRIMARY KEY,
    message_id UUID                     NOT NULL,
    user_id    UUID                     NOT NULL,
    status     VARCHAR(32)              NOT NULL,
    status_at  TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT fk_message_status_message
        FOREIGN KEY (message_id)
            REFERENCES message (id)
            ON DELETE CASCADE
);


--changeset Mihail:0402-indexs-message-status
CREATE INDEX IF NOT EXISTS ix_message_status_user ON message_status (user_id, status);
CREATE UNIQUE INDEX IF NOT EXISTS ux_message_status_message_user ON message_status (message_id, user_id);