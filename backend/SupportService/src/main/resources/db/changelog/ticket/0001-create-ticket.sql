--liquibase formatted sql

--changeset Mihail:0101-create-ticket
CREATE TABLE IF NOT EXISTS tickets
(
    id             UUID PRIMARY KEY,
    user_id        UUID                     NOT NULL,
    assigned_to_id UUID,
    subject        VARCHAR(255)             NOT NULL,
    status         varchar(50)              NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at     TIMESTAMP WITH TIME ZONE,
    closed_at      TIMESTAMP WITH TIME ZONE
);

--changeset Mihail:0102-indexes
CREATE INDEX idx_tickets_user_id ON tickets(user_id);
CREATE INDEX idx_tickets_status ON tickets(status);
CREATE INDEX idx_tickets_created_at ON tickets(created_at);
