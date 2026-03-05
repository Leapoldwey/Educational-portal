--liquibase formatted sql

--changeset Mihail:0201-create-users
CREATE TABLE users
(
    id         uuid PRIMARY KEY,
    email      varchar(254) NOT NULL UNIQUE,
    password   varchar(254) NOT NULL,
    status     varchar(50),
    created_at timestamp,
    last_login timestamp
);

--changeset Mihail:0202-create-users-roles
CREATE TABLE users_roles
(
    user_id uuid NOT NULL,
    role_id uuid NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_users_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_users_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
);

--changeset Mihail:0203-indexes-users
CREATE INDEX IF NOT EXISTS idx_users_created_at ON users (created_at);
CREATE INDEX IF NOT EXISTS idx_users_email_lower ON users (lower(email));

--changeset Mihail:0204-indexes-for-finding-users
CREATE INDEX IF NOT EXISTS ix_user_email_trgm ON users USING gin (email gin_trgm_ops);
CREATE INDEX IF NOT EXISTS ix_user_email_lower ON users (lower(email));