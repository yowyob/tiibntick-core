--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — the money rules of the platform (D-361 cash closure, D-367 agency share,
-- D-369 unpaid reminder, D-373 cash on delivery ceiling and cancellation fee).

--changeset MANFOUO_Braun:admin-016-money-rules
--comment: Cash variance threshold, remit deadline (hours), agency share (%), cash-on-delivery ceiling, cancellation fee (%), unpaid reminder (days).
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS money_cash_variance_threshold  NUMERIC(14, 2) NOT NULL DEFAULT 500,
    ADD COLUMN IF NOT EXISTS money_cash_remit_deadline_h    INTEGER        NOT NULL DEFAULT 48,
    ADD COLUMN IF NOT EXISTS money_agency_share_percent     NUMERIC(5, 2)  NOT NULL DEFAULT 10,
    ADD COLUMN IF NOT EXISTS money_cod_max_amount           NUMERIC(14, 2) NOT NULL DEFAULT 200000,
    ADD COLUMN IF NOT EXISTS money_cancellation_fee_percent NUMERIC(5, 2)  NOT NULL DEFAULT 20,
    ADD COLUMN IF NOT EXISTS money_unpaid_reminder_days     INTEGER        NOT NULL DEFAULT 7;
--rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS money_cash_variance_threshold, DROP COLUMN IF EXISTS money_cash_remit_deadline_h, DROP COLUMN IF EXISTS money_agency_share_percent, DROP COLUMN IF EXISTS money_cod_max_amount, DROP COLUMN IF EXISTS money_cancellation_fee_percent, DROP COLUMN IF EXISTS money_unpaid_reminder_days;
