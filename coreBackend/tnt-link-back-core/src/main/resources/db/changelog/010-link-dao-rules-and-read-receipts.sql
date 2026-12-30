-- liquibase formatted sql
-- changeset manfouo-braun:010-link-dao-rules-and-read-receipts
-- comment: Link DAO typed rules (D-245): a proposal may carry one rule, an approved rule governs the zone, warning first; notification read receipts
ALTER TABLE tnt_link.dao_proposals
    ADD COLUMN IF NOT EXISTS rule_type VARCHAR(32),
    ADD COLUMN IF NOT EXISTS rule_value VARCHAR(200);

ALTER TABLE tnt_link.dao_zones
    ADD COLUMN IF NOT EXISTS rule_enforcement VARCHAR(8) NOT NULL DEFAULT 'WARN';

CREATE TABLE IF NOT EXISTS tnt_link.dao_zone_rules (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    zone_id UUID NOT NULL REFERENCES tnt_link.dao_zones (id),
    proposal_id UUID NOT NULL UNIQUE REFERENCES tnt_link.dao_proposals (id),
    rule_type VARCHAR(32) NOT NULL,
    rule_value VARCHAR(200) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_dao_zone_rules_zone ON tnt_link.dao_zone_rules (tenant_id, zone_id, active);

CREATE TABLE IF NOT EXISTS tnt_link.notification_reads (
    recipient_id VARCHAR(64) NOT NULL,
    notification_id VARCHAR(64) NOT NULL,
    tenant_id VARCHAR(64) NOT NULL,
    read_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (recipient_id, notification_id)
);
-- rollback DROP TABLE IF EXISTS tnt_link.notification_reads; DROP TABLE IF EXISTS tnt_link.dao_zone_rules; ALTER TABLE tnt_link.dao_zones DROP COLUMN IF EXISTS rule_enforcement; ALTER TABLE tnt_link.dao_proposals DROP COLUMN IF EXISTS rule_type, DROP COLUMN IF EXISTS rule_value;
