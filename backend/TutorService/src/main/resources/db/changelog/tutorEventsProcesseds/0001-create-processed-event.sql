--liquibase formatted sql

--changeset Mihail:0801-create-tutor-processed-event
CREATE TABLE IF NOT EXISTS tutor_events_processeds
(
    message_id   uuid PRIMARY KEY,
    event_type   text      NOT NULL,
    aggregate_id uuid      NOT NULL,
    processed_at timestamp NOT NULL DEFAULT now()
);

--changeset Mihail:0802-indexes
ALTER TABLE tutor_events_processeds
    ADD CONSTRAINT unique_aggregate_event UNIQUE (aggregate_id, event_type);

--changeset Mihail:0803-rename-pk
ALTER TABLE tutor_events_processeds
    RENAME COLUMN message_id to id;