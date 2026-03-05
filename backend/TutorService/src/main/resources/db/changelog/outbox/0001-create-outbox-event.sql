--liquibase formatted sql

--changeset Mihail:0701-create-outbox-event
CREATE TABLE outbox_events
(
    id             uuid PRIMARY KEY,
    aggregate_type varchar(200),
    aggregate_id   uuid,
    event_type     varchar(200),
    payload        jsonb,
    created_at     timestamp,
    sent           boolean NOT NULL DEFAULT false,
    sent_at        timestamp
);

--changeset Mihail:0702-indexes-outbox-event
CREATE INDEX IF NOT EXISTS idx_outbox_sent_created_at ON outbox_events (sent, created_at);
CREATE INDEX IF NOT EXISTS idx_outbox_aggregate ON outbox_events (aggregate_type, aggregate_id);
CREATE INDEX IF NOT EXISTS idx_outbox_event_type ON outbox_events (event_type);

--changeset Mihail:0703-drop-columns
DROP INDEX IF EXISTS idx_outbox_sent_created_at;
ALTER TABLE outbox_events DROP COLUMN sent;
ALTER TABLE outbox_events DROP COLUMN created_at;