--liquibase formatted sql
--changeset agency-org:009_branch_hub_photo
--comment: (2026-12-25). Cover photo of a branch and of an agency relay point: URL of the image uploaded through /api/v1/media/upload. Additive and nullable.

ALTER TABLE agency_org.agency_branches
    ADD COLUMN IF NOT EXISTS photo_url VARCHAR(1024);

ALTER TABLE agency_org.agency_relay_hubs
    ADD COLUMN IF NOT EXISTS photo_url VARCHAR(1024);
