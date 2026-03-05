--liquibase formatted sql

--changeset Mihail:0201-create-slot-instance
CREATE TABLE IF NOT EXISTS slot_instance
(
    id                   uuid PRIMARY KEY,
    availability_slot_id uuid        NOT NULL,
    tutor_id             uuid        NOT NULL,
    date                 date        NOT NULL,
    start_time           timestamp   NOT NULL,
    end_time             timestamp   NOT NULL,
    status               varchar(20) NOT NULL,
    booking_id           uuid,
    version              bigint NOT NULL DEFAULT 0,
    CONSTRAINT slot_instance_avail_date_unique UNIQUE (availability_slot_id, date),
    CONSTRAINT fk_slot_instance_availability
        FOREIGN KEY (availability_slot_id)
            REFERENCES availability_slot(id)
            ON DELETE CASCADE
);

--changeset Mihail:0202-indexes-slot-instance
CREATE INDEX IF NOT EXISTS idx_slot_instance_tutor_date_start ON slot_instance(tutor_id, date, start_time);

--changeset Mihail:0203-add-unique-index-slot-instance
CREATE UNIQUE INDEX IF NOT EXISTS ux_slot_instance_availability_date
    ON slot_instance (availability_slot_id, date);