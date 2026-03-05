--liquibase formatted sql

--changeset Mihail:0101-create-video-entity
CREATE TABLE IF NOT EXISTS video_meetings
(
    id                  UUID PRIMARY KEY,

    booking_id          UUID                     NOT NULL,

    provider            VARCHAR(50)              NOT NULL,

    external_meeting_id VARCHAR(100)             NOT NULL,

    join_url            TEXT                     NOT NULL,

    start_url           TEXT                     NOT NULL,

    status              VARCHAR(50)              NOT NULL,

    created_at          TIMESTAMP WITH TIME ZONE NOT NULL,

    deleted_at          TIMESTAMP WITH TIME ZONE
);


--changeset Mihail:0102-indexes
CREATE INDEX IF NOT EXISTS idx_video_meetings_booking_id
    ON video_meetings(booking_id);

CREATE INDEX IF NOT EXISTS idx_video_meetings_created_at
    ON video_meetings(created_at);