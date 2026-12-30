--liquibase formatted sql
-- Module: tnt-administration-core — Market rules chosen by the administrator (D-372, D-383).

--changeset tiibntick-core:admin-017-market-rules
--comment: Platform commission on a Market order (0.1000 = 10 % by default) and days before a quote request expires (7 by default).
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS market_commission_rate   NUMERIC(5, 4) NOT NULL DEFAULT 0.1000,
    ADD COLUMN IF NOT EXISTS market_quote_expiry_days INTEGER       NOT NULL DEFAULT 7;
--rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS market_commission_rate, DROP COLUMN IF EXISTS market_quote_expiry_days;
