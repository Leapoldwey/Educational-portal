--liquibase formatted sql

--changeset Mihail:0401-create-outbox-event
CREATE TABLE IF NOT EXISTS outbox_events
(
    id             uuid PRIMARY KEY,
    aggregate_type varchar(200),
    aggregate_id   uuid,
    event_type     varchar(200),
    payload        jsonb,
    sent_at        timestamp
);

--changeset Mihail:0402-indexes-outbox-event
CREATE INDEX IF NOT EXISTS idx_outbox_aggregate ON outbox_events (aggregate_type, aggregate_id);
CREATE INDEX IF NOT EXISTS idx_outbox_event_type ON outbox_events (event_type);
