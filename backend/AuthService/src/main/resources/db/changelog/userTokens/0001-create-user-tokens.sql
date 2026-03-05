--liquibase formatted sql

--changeset Mihail:0401-create-user-tokens
CREATE TABLE user_tokens
(
    id         uuid PRIMARY KEY,
    user_id    uuid         NOT NULL,
    type       varchar(50)  NOT NULL,
    token_hash varchar(512) NOT NULL,
    meta       text,
    used       boolean      NOT NULL DEFAULT false,
    expires_at timestamp    NOT NULL,
    created_at timestamp    NOT NULL
);

--changeset Mihail:0402-indexes-user-tokens
ALTER TABLE user_tokens ADD CONSTRAINT uq_user_tokens_token_hash UNIQUE (token_hash);

CREATE INDEX IF NOT EXISTS idx_user_tokens_hash_type_used ON user_tokens (token_hash, type, used);
CREATE INDEX IF NOT EXISTS idx_user_tokens_expires_at ON user_tokens (expires_at);
CREATE INDEX IF NOT EXISTS idx_user_tokens_user_id ON user_tokens (user_id);

