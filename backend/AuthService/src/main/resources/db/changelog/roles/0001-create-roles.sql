--liquibase formatted sql

--changeset Mihail:0301-create-roles
CREATE TABLE roles
(
    id   uuid PRIMARY KEY,
    name varchar(50) NOT NULL UNIQUE
);