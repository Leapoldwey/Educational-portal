--liquibase formatted sql

--changeset Mihail:0401-create-student-reminder
CREATE TABLE IF NOT EXISTS student_reminder
(
    id         uuid PRIMARY KEY,
    student_id uuid NOT NULL,
    start_time timestamp,
    end_time   timestamp,
    title      varchar(100),
    note       varchar(2000)
);
