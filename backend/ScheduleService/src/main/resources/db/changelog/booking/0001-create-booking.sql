--liquibase formatted sql

--changeset Mihail:0301-create-booking
CREATE TABLE IF NOT EXISTS booking
(
    id                  uuid PRIMARY KEY,
    tutor_id            uuid,
    student_id          uuid,
    start_time          timestamp,
    end_time            timestamp,
    slot_instance_id    uuid,
    status              varchar(20),
    from_tutor_schedule boolean NOT NULL DEFAULT false
);

--changeset Mihail:0302-indexes-booking
CREATE INDEX IF NOT EXISTS idx_booking_tutor_start ON booking(tutor_id, start_time);
CREATE INDEX IF NOT EXISTS idx_booking_student_start ON booking(student_id, start_time);

--changeset Mihail:0302-alter-booking-add-new-column
ALTER TABLE booking
    ADD COLUMN meeting_url text