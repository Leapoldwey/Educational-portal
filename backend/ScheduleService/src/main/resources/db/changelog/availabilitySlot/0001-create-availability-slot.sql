--liquibase formatted sql

--changeset Mihail:0101-create-availability-slot
CREATE TABLE IF NOT EXISTS availability_slot
(
    id          uuid PRIMARY KEY,
    tutor_id    uuid        NOT NULL,
    day_of_week varchar(10),
    start_time  time,
    end_time    time,
    active      boolean NOT NULL DEFAULT true
);

--changeset Mihail:0102-indexes-availability-slo
CREATE INDEX IF NOT EXISTS idx_availability_slot_tutor ON availability_slot(tutor_id);
