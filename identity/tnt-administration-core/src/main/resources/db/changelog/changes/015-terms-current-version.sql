--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — the version of the terms of use people must have accepted (D-377).

--changeset MANFOUO_Braun:admin-015-terms-current-version
--comment: NULL = no version required (nothing is asked). Up to 16 characters, like the version a person accepts.
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS terms_current_version VARCHAR(16);
--rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS terms_current_version;
