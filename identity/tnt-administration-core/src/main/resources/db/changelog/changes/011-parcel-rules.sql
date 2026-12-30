--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — parcel rules chosen by the administrator: fee when the recipient changes after the pickup (D-315).

--changeset MANFOUO_Braun:admin-011-parcel-rules
--comment: Fixed fee (500 XAF by default) added to the delivery price when the sender changes the recipient once the parcel was picked up.
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS recipient_change_fee       NUMERIC(14, 2) NOT NULL DEFAULT 500,
    ADD COLUMN IF NOT EXISTS recipient_change_currency  VARCHAR(8)     NOT NULL DEFAULT 'XAF';
--rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS recipient_change_fee, DROP COLUMN IF EXISTS recipient_change_currency;
