--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — limits on wrong handover codes (D-269): attempts, block duration, alert threshold.

--changeset tnt-administration-core:008 labels:administration
-- comment: After 5 wrong codes in a row a handover step is blocked for 15 minutes; an administrator is told at 10 wrong codes in all. All three are changeable by the platform administrator.
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS handover_max_attempts     INTEGER NOT NULL DEFAULT 5,
    ADD COLUMN IF NOT EXISTS handover_block_minutes    INTEGER NOT NULL DEFAULT 15,
    ADD COLUMN IF NOT EXISTS handover_alert_threshold  INTEGER NOT NULL DEFAULT 10;

-- rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS handover_max_attempts, DROP COLUMN IF EXISTS handover_block_minutes, DROP COLUMN IF EXISTS handover_alert_threshold;
