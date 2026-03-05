--liquibase formatted sql

--changeset Mihail:0501-create-weekly-availability
CREATE TABLE IF NOT EXISTS weekly_availability
(
    id       uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    tutor_id uuid NOT NULL UNIQUE
);
