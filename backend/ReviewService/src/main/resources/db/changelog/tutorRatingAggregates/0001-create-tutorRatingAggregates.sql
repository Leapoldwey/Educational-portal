--liquibase formatted sql

--changeset Mihail:0301-create-tutor-rating-aggregates
CREATE TABLE IF NOT EXISTS tutor_rating_aggregates
(
    tutor_id      uuid PRIMARY KEY,
    avg_rating    numeric(3, 2) NOT NULL DEFAULT 0.00,
    reviews_count integer       NOT NULL DEFAULT 0,
    last_updated  timestamptz   NOT NULL DEFAULT now()
);

--changeset Mihail:0302-indexes-tutor-rating-aggregates
CREATE INDEX IF NOT EXISTS idx_tutor_rating_avg ON tutor_rating_aggregates (avg_rating DESC);
CREATE INDEX IF NOT EXISTS idx_tutor_rating_updated ON tutor_rating_aggregates (last_updated DESC);
