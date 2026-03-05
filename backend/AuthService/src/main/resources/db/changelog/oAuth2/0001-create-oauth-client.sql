--liquibase formatted sql

--changeset Mihail:0801-create-oath2
CREATE TABLE oauth2_registered_client
(
    id                            uuid primary key,
    client_id                     VARCHAR(255) not null unique,
    client_id_issued_at           timestamptz,
    client_secret                 varchar(255),
    client_secret_expires_at      timestamptz,
    client_name                   varchar(255),
    client_authentication_methods text,
    authorization_grant_types     text,
    redirect_uris                 text,
    scopes                        text,
    client_settings               text,
    token_settings                text
);

--changeset Mihail:0802-indexes-oauth2
CREATE INDEX idx_oauth2_registered_client_client_id ON oauth2_registered_client (client_id);
CREATE INDEX idx_oauth2_registered_client_client_name ON oauth2_registered_client (client_name);

--changeset Mihail:0803-update-add-field
ALTER TABLE oauth2_registered_client
ADD COLUMN post_logout_redirect_uris text;
