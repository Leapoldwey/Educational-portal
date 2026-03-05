--liquibase formatted sql

--changeset Mihail:0501-create-tutor-profiles
CREATE TABLE tutor_profiles
(
    id               uuid PRIMARY KEY,
    user_id          uuid NOT NULL UNIQUE,
    display_name     varchar(100),
    avatar_url       text,
    birth_date       date,
    experience_years integer,
    bio              text,
    hourly_rate      numeric(10,2),
    languages        jsonb,
    location         jsonb,
    sex              varchar(16),
    created_at       timestamp,
    updated_at       timestamp,
    status           varchar(32),
    visible          boolean NOT NULL DEFAULT false,
    views            bigint DEFAULT 0,
    orders_count     integer DEFAULT 0,
    rating_avg       numeric(3,2),
    rating_count     integer
);

--changeset Mihail:0502-indexes-tutor-profiles
CREATE INDEX IF NOT EXISTS idx_tutor_profiles_user_id ON tutor_profiles (user_id);
CREATE INDEX IF NOT EXISTS idx_tutor_profiles_visible ON tutor_profiles (visible);
CREATE INDEX IF NOT EXISTS idx_tutor_profiles_status ON tutor_profiles (status);
CREATE INDEX IF NOT EXISTS idx_tutor_profiles_rating_avg ON tutor_profiles (rating_avg);

--changeset Mihail:0503-add-new-columns
ALTER TABLE tutor_profiles
    ADD COLUMN grade varchar(50);
ALTER TABLE tutor_profiles
    ADD COLUMN stage varchar(50);

--changeset Mihail:0504-change-default-value
ALTER TABLE tutor_profiles
    ALTER COLUMN visible SET DEFAULT true;
