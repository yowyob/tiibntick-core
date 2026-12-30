-- liquibase formatted sql
-- changeset manfouo-braun:009-link-privacy-moderation-expiry
-- comment: Link rights and privacy (D-241): who shares a position and how precisely, moderation by administrators, alerts that really expire and cannot be confirmed twice by the same person
ALTER TABLE tnt_link.network_nodes
    ADD COLUMN IF NOT EXISTS location_sharing VARCHAR(12) NOT NULL DEFAULT 'OFF',
    ADD COLUMN IF NOT EXISTS hidden_by_admin BOOLEAN NOT NULL DEFAULT FALSE;
-- A node somebody registered on purpose already chose to be on the map: keep it visible, approximately.
UPDATE tnt_link.network_nodes SET location_sharing = 'APPROXIMATE' WHERE projected = FALSE;

ALTER TABLE tnt_link.network_alerts
    ADD COLUMN IF NOT EXISTS expires_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS moderation_reason VARCHAR(500),
    ADD COLUMN IF NOT EXISTS moderated_by UUID;
-- Alerts that existed before expiry was real get one day from their creation.
UPDATE tnt_link.network_alerts SET expires_at = created_at + INTERVAL '24 hours' WHERE expires_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_network_alerts_expiry ON tnt_link.network_alerts (status, expires_at);

CREATE TABLE IF NOT EXISTS tnt_link.alert_confirmations (
    alert_id UUID NOT NULL REFERENCES tnt_link.network_alerts (id),
    actor_id UUID NOT NULL,
    tenant_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (alert_id, actor_id)
);
-- rollback DROP TABLE IF EXISTS tnt_link.alert_confirmations; DROP INDEX IF EXISTS tnt_link.idx_network_alerts_expiry; ALTER TABLE tnt_link.network_alerts DROP COLUMN IF EXISTS expires_at, DROP COLUMN IF EXISTS moderation_reason, DROP COLUMN IF EXISTS moderated_by; ALTER TABLE tnt_link.network_nodes DROP COLUMN IF EXISTS location_sharing, DROP COLUMN IF EXISTS hidden_by_admin;
