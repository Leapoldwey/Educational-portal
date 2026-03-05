--liquibase formatted sql

--changeset Mihail:0202-create-message
CREATE TABLE messages
(
    id          UUID PRIMARY KEY,
    ticket_id   UUID                     NOT NULL,
    author_id   UUID                     NOT NULL,
    author_role varchar(50)              NOT NULL,
    content     TEXT                     NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_messages_ticket FOREIGN KEY (ticket_id)
        REFERENCES tickets (id) ON DELETE CASCADE
);

--changeset Mihail:0202-indexes
CREATE INDEX idx_messages_ticket_id ON messages (ticket_id);
CREATE INDEX idx_messages_author_id ON messages (author_id);
