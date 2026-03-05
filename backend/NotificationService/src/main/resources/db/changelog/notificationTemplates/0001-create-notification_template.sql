--liquibase formatted sql

--changeset Mihail:0501-create-notification_deliveries
CREATE TABLE IF NOT EXISTS notification_template
(
    id               uuid PRIMARY KEY,
    code             varchar(255),
    name             varchar(255),
    description      text,
    subject_template varchar(255),
    body_template    text,
    created_at       timestamptz,
    updated_at       timestamptz
);



