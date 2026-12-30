-- liquibase formatted sql
-- changeset manfouo-braun:016-link-node-hidden-by-standing
-- comment: LA-3 (D-292) a suspended or banned person leaves the Link map for everybody else. A flag of its own, so that lifting a sanction never shows again a node an administrator hid by moderation (hidden_by_admin), and the other way round.
ALTER TABLE tnt_link.network_nodes
    ADD COLUMN IF NOT EXISTS hidden_by_standing BOOLEAN NOT NULL DEFAULT FALSE;
-- rollback ALTER TABLE tnt_link.network_nodes DROP COLUMN IF EXISTS hidden_by_standing;
