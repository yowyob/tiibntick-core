-- liquibase formatted sql
-- changeset manfouo-braun:014-link-pooling-road-checked
-- comment: pooling kilometres are confirmed by the routing service when it answers (D-248)
ALTER TABLE tnt_link.pooling_suggestions ADD COLUMN IF NOT EXISTS road_checked BOOLEAN NOT NULL DEFAULT FALSE;
-- rollback ALTER TABLE tnt_link.pooling_suggestions DROP COLUMN IF EXISTS road_checked;
