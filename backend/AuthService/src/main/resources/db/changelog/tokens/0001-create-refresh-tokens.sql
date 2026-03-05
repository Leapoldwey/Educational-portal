--liquibase formatted sql

--changeset Mihail:0501-create-refresh-tokens
CREATE TABLE refresh_tokens
(
    id          uuid PRIMARY KEY,
    user_id     uuid         NOT NULL,
    token_hash  varchar(512) NOT NULL,
    issued_at   timestamp,
    expires_at  timestamp,
    revoked     boolean      NOT NULL DEFAULT false,
    replaced_by uuid,
    device_info varchar(1024)
);

--changeset Mihail:0502-indexes-refresh-tokens
CREATE UNIQUE INDEX IF NOT EXISTS uq_refresh_tokens_token_hash ON refresh_tokens (token_hash);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires_at ON refresh_tokens (expires_at);
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_revoked_issued_at ON refresh_tokens (revoked, issued_at);
