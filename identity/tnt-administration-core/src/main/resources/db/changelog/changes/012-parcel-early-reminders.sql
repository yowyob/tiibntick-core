--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — days after the deposit of the two reminders sent while a parcel waits at its destination relay (D-341).

--changeset MANFOUO_Braun:admin-012-parcel-early-reminders
--comment: First and second reminder, in days after the deposit at the destination relay (1 and 4 by default, 0 = none).
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS early_reminder_first_day   INTEGER NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS early_reminder_second_day  INTEGER NOT NULL DEFAULT 4;
--rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS early_reminder_first_day, DROP COLUMN IF EXISTS early_reminder_second_day;
