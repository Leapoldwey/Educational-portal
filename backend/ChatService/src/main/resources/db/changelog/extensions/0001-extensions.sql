--liquibase formatted sql

--changeset Mihail:0001-create-extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

--changeset Mihail:0002-create-extensions
CREATE EXTENSION IF NOT EXISTS pg_trgm;
