--liquibase formatted sql

--changeset Mihail:0101-create-outbox-event
CREATE TABLE IF NOT EXISTS notifications
(
    id                uuid PRIMARY KEY,
    user_id           uuid NOT NULL,
    title             text NOT NULL,
    body              text,
    metadata          jsonb,
    status            varchar(50),
    priority          integer DEFAULT 3,
    created_at        timestamptz,
    updated_at        timestamptz,
    read              boolean,
    source_event_type text,
    source_event_id   uuid,
    expires_at        timestamptz
);

--changeset Mihail:0102-indexes
create unique index if not exists ux_notification_event_user
    on notifications (source_event_type, source_event_id, user_id);

