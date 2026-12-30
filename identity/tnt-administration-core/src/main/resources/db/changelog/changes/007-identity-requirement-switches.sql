--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — the three identity switches of the platform (D-262 Q4, Q17, Q18).

--changeset tnt-administration-core:007 labels:administration
-- comment: Delivering asks for a verified identity only when the administrator switches it on (default off); withdrawing money and operating a relay point ask for it by default.
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS require_identity_for_delivery       BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS identity_for_delivery_effective_at  TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS require_identity_for_withdrawal     BOOLEAN     NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS require_identity_for_relay_ops      BOOLEAN     NOT NULL DEFAULT TRUE;

-- rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS require_identity_for_delivery, DROP COLUMN IF EXISTS identity_for_delivery_effective_at, DROP COLUMN IF EXISTS require_identity_for_withdrawal, DROP COLUMN IF EXISTS require_identity_for_relay_ops;
