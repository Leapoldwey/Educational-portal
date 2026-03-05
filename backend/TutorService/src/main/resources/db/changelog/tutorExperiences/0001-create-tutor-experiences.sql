--liquibase formatted sql

--changeset Mihail:0401-create-tutor-experiences
CREATE TABLE tutor_experiences
(
    id           uuid PRIMARY KEY,
    tutor_id     uuid NOT NULL,
    position     varchar(100),
    organization varchar(255),
    start_date   date,
    end_date     date,
    description  text,
    order_index  integer,

    CONSTRAINT fk_tutor_experiences_tutor FOREIGN KEY (tutor_id) REFERENCES tutor_profiles (id) ON DELETE CASCADE
);

--changeset Mihail:0402-indexes-tutor-experiences
CREATE INDEX IF NOT EXISTS idx_tutor_experiences_tutor_id ON tutor_experiences (tutor_id);
CREATE INDEX IF NOT EXISTS idx_tutor_experiences_order_index ON tutor_experiences (order_index);
