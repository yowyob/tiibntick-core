-- liquibase formatted sql
-- changeset manfouo-braun:008-network-nodes-projection
-- comment: Link network is projected automatically from actors and relay hubs (D-239): remember when a node was last seen, its display name, and whether it was projected rather than registered by hand
ALTER TABLE tnt_link.network_nodes
    ADD COLUMN IF NOT EXISTS last_seen_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS display_name VARCHAR(200),
    ADD COLUMN IF NOT EXISTS projected BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS idx_network_nodes_last_seen ON tnt_link.network_nodes (tenant_id, last_seen_at);
-- rollback DROP INDEX IF EXISTS tnt_link.idx_network_nodes_last_seen; ALTER TABLE tnt_link.network_nodes DROP COLUMN IF EXISTS last_seen_at, DROP COLUMN IF EXISTS display_name, DROP COLUMN IF EXISTS projected;
