--liquibase formatted sql

--changeset Mihail:0301-create-notification_deliveries
CREATE TABLE IF NOT EXISTS delivery_attempts
(
    id                     uuid PRIMARY KEY,
    notification_id        uuid NOT NULL,
    channel                varchar(50),
    attempted_at           timestamptz,
    success                boolean,
    provider_response_code text,
    error_message          text,
    attempt_number         int,
    metadata               jsonb,
    CONSTRAINT fk_delivery_attempts_notification FOREIGN KEY (notification_id) REFERENCES notifications (id) ON DELETE CASCADE
);



