--liquibase formatted sql

--changeset Mihail:0401-create-notification_deliveries
CREATE TABLE IF NOT EXISTS notification_preferences
(
    user_id          uuid PRIMARY KEY,
    channels_enabled jsonb,
    rules            jsonb,
    updated_at       timestamptz
);



