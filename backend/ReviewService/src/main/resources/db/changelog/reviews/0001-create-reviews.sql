--liquibase formatted sql

--changeset Mihail:0201-create-reviews
CREATE TABLE IF NOT EXISTS reviews
(
    id         uuid PRIMARY KEY,
    tutor_id   uuid        NOT NULL,
    student_id uuid        NOT NULL,
    booking_id uuid,
    rating     smallint    NOT NULL CHECK (rating BETWEEN 1 AND 5),
    text       text,
    visible    boolean     NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz          DEFAULT now()
);

--changeset Mihail:0202-indexes-reviews
CREATE INDEX IF NOT EXISTS idx_reviews_tutor_created_at ON reviews (tutor_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_reviews_student_id ON reviews (student_id);
CREATE INDEX IF NOT EXISTS idx_reviews_tutor_rating ON reviews (tutor_id, rating);

--changeset Mihail:0203-add-column
ALTER TABLE reviews
    ADD COLUMN student_name varchar(255);

--changeset Mihail:0204-add-column
ALTER TABLE reviews
    ADD COLUMN status varchar(50);