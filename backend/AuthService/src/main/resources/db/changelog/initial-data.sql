--liquibase formatted sql

--changeset Mihail:1.0.0
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

--changeset Mihail:1.0.1-insert-roles
INSERT INTO roles(id, name)
VALUES (uuid_generate_v4(), 'ROLE_SUPERADMIN'),
       (uuid_generate_v4(), 'ROLE_ADMIN'),
       (uuid_generate_v4(), 'ROLE_TUTOR'),
       (uuid_generate_v4(), 'ROLE_STUDENT')
    ON CONFLICT (name) DO NOTHING;

--changeset Mihail:1.0.2-insert-roles
INSERT INTO users(id, email, password, status, created_at)
VALUES (uuid_generate_v4(), 'leapold@mail.ru',
        '$2a$12$iNdqCl6YQGlHrMu.qg5oO.h9kNajUfgBKaAcfbr0KUjWeIAeLtd4C', 'ACTIVE', now()),
       (uuid_generate_v4(), 'a@mail.ru',
        '$2a$12$iNdqCl6YQGlHrMu.qg5oO.h9kNajUfgBKaAcfbr0KUjWeIAeLtd4C', 'ACTIVE', now()),
       (uuid_generate_v4(), 'b@mail.ru',
        '$2a$12$iNdqCl6YQGlHrMu.qg5oO.h9kNajUfgBKaAcfbr0KUjWeIAeLtd4C', 'ACTIVE', now())
    ON CONFLICT (email) DO NOTHING;

--changeset Mihail:1.0.3-insert-roles
INSERT INTO users_roles(user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'ROLE_SUPERADMIN'
WHERE u.email = 'leapold@mail.ru'
    ON CONFLICT DO NOTHING;

--changeset Mihail:1.0.4-insert-roles
INSERT INTO users_roles(user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'ROLE_ADMIN'
WHERE u.email = 'a@mail.ru'
ON CONFLICT DO NOTHING;

--changeset Mihail:1.0.5-insert-roles
INSERT INTO users_roles(user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'ROLE_STUDENT'
WHERE u.email = 'b@mail.ru'
ON CONFLICT DO NOTHING;

--changeset Mihail:1.0.6-insert-roles
INSERT INTO users_roles(user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'ROLE_TUTOR'
WHERE u.email = 'leapold@mail.ru'
ON CONFLICT DO NOTHING;

--changeset Mihail:1.0.7-insert-roles
INSERT INTO users_roles(user_id, role_id)
SELECT u.id, r.id
FROM users u
         JOIN roles r ON r.name = 'ROLE_STUDENT'
WHERE u.email = 'leapold@mail.ru'
ON CONFLICT DO NOTHING;