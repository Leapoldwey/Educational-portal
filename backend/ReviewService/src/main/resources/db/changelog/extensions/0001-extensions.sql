--liquibase formatted sql

--changeset Mihail:0001-create-extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";