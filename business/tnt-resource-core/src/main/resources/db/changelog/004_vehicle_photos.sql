--liquibase formatted sql
-- Author: MANFOUO Braun

--changeset tnt-resource:d406-001-vehicle-photos labels:resource,pictures
-- comment: D-406 - every vehicle has pictures (six at most), one address per line. Additive and idempotent.
ALTER TABLE tnt_vehicles ADD COLUMN IF NOT EXISTS photo_urls TEXT;
