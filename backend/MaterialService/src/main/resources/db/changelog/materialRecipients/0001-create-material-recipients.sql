--liquibase formatted sql

--changeset Mihail:0201-create-material-recipients
CREATE TABLE material_recipients
(
    id                   uuid PRIMARY KEY,
    material_id          uuid      NOT NULL,
    recipient_id         uuid      NOT NULL,
    assigned_by_tutor_id uuid      NOT NULL,
    assigned_at          timestamp NOT NULL,
    seen                 boolean   NOT NULL DEFAULT false,
    CONSTRAINT fk_material_recipient_material FOREIGN KEY (material_id) REFERENCES materials (id) ON DELETE CASCADE,
    CONSTRAINT ux_material_recipient_material_recipient UNIQUE (material_id, recipient_id)
);

--changeset Mihail:0202-indexes-material-recipients
CREATE INDEX IF NOT EXISTS idx_mrec_assigned_by ON material_recipients (assigned_by_tutor_id);
CREATE INDEX IF NOT EXISTS idx_mrec_recipient_id ON material_recipients (recipient_id);