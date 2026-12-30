--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — the administrator journal also refuses TRUNCATE (audit 2026-12-25, IDF-010).

--changeset MANFOUO_Braun:admin-014-admin-actions-no-truncate splitStatements:false
--comment: The row trigger of 006 does not fire on TRUNCATE; a statement trigger closes that door.
DROP TRIGGER IF EXISTS trg_admin_actions_no_truncate ON administration.tnt_admin_actions;
CREATE TRIGGER trg_admin_actions_no_truncate
    BEFORE TRUNCATE ON administration.tnt_admin_actions
    FOR EACH STATEMENT EXECUTE FUNCTION administration.tnt_admin_actions_immutable();
--rollback DROP TRIGGER IF EXISTS trg_admin_actions_no_truncate ON administration.tnt_admin_actions;
