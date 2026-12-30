--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — delivery operating rules chosen by the administrator (wave 4: D-368, D-371, D-374).

--changeset MANFOUO_Braun:admin-v4c-001-delivery-ops-rules
--comment: Proof of delivery required to close (off), couriers notified per offer (10), indemnity ceiling (50 000), declared value above which a verified identity is asked (100 000), currency of both amounts (XAF).
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS proof_required                 BOOLEAN        NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS matching_max_notified          INTEGER        NOT NULL DEFAULT 10,
    ADD COLUMN IF NOT EXISTS compensation_cap               NUMERIC(14, 2) NOT NULL DEFAULT 50000,
    ADD COLUMN IF NOT EXISTS declared_value_identity_threshold NUMERIC(14, 2) NOT NULL DEFAULT 100000,
    ADD COLUMN IF NOT EXISTS delivery_ops_currency          VARCHAR(8)     NOT NULL DEFAULT 'XAF';
--rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS proof_required, DROP COLUMN IF EXISTS matching_max_notified, DROP COLUMN IF EXISTS compensation_cap, DROP COLUMN IF EXISTS declared_value_identity_threshold, DROP COLUMN IF EXISTS delivery_ops_currency;
