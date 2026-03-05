--liquibase formatted sql

--changeset Mihail:0701-create-weekly-time-slot
CREATE TABLE IF NOT EXISTS weekly_time_slot
(
    id                     uuid PRIMARY KEY,
    weekly_availability_id uuid        NOT NULL,
    day_of_week            varchar(10) NOT NULL,
    start_time             time,
    end_time               time,
    CONSTRAINT fk_weekly_time_slot_weekly_availability
        FOREIGN KEY (weekly_availability_id)
            REFERENCES weekly_availability(id)
            ON DELETE CASCADE
);

--changeset Mihail:0502-indexes-weekly-time-slot
CREATE INDEX IF NOT EXISTS idx_weekly_time_slot_weekly_availability ON weekly_time_slot(weekly_availability_id);
