--liquibase formatted sql

--changeset Mihail:0201-create-notification_deliveries
CREATE TABLE IF NOT EXISTS notification_deliveries
(
    id                uuid PRIMARY KEY,
    notification_id   uuid NOT NULL,
    channel           varchar(50),
    status            varchar(50),
    provider_response text,
    error_message     text,
    last_attempt_at   timestamptz,
    CONSTRAINT fk_notification_deliveries_notification FOREIGN KEY (notification_id) REFERENCES notifications (id) ON DELETE CASCADE
);

--changeset Mihail:0202-indexes
create unique index ux_notification_deliveries_notification_channel
    on notification_deliveries (notification_id, channel);



